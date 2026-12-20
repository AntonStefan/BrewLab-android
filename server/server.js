// BrewLab mock backend: a tiny REST API with zero dependencies (only Node.js built-ins).
//
//   node server/server.js            -> starts on http://localhost:8080
//   node server/server.js --reset    -> wipes server/db.json and starts from the seed catalog
//
// The Android emulator reaches this server at http://10.0.2.2:8080/ (10.0.2.2 = the host PC).
// Data is persisted to server/db.json so it survives restarts (the file is git-ignored).

const http = require("http");
const fs = require("fs");
const path = require("path");

const PORT = Number(process.env.PORT) || 8080;
const DB_FILE = path.join(__dirname, "db.json");

// Real roaster/brand + bean names. Photos are freely licensed coffee photos from Wikimedia Commons.
const commons = (file) => `https://upload.wikimedia.org/wikipedia/commons/thumb/${file}/960px-${file.split("/").pop()}`;

const SEED = {
  beans: [
    { id: 1, name: "Etolia Ethiopia Yirgacheffe", roastLevel: "Light", baselineMicrons: 720, imageUrl: commons("e/e1/Arabica_cherry_coffee.jpg") },
    { id: 2, name: "Lavazza Qualità Rossa", roastLevel: "Medium", baselineMicrons: 600, imageUrl: commons("9/9f/Cafe_granos.jpg") },
    { id: 3, name: "illy Classico Espresso", roastLevel: "Medium", baselineMicrons: 300, imageUrl: commons("2/21/Another_closer_look_at_the_roasted_coffee_beans.jpg") },
    { id: 4, name: "Lavazza Super Crema", roastLevel: "Medium", baselineMicrons: 320, imageUrl: commons("6/6f/Beans_in_motion_-_Flickr_-_Pasi_Mammela.jpg") },
    { id: 5, name: "Starbucks Pike Place Roast", roastLevel: "Medium", baselineMicrons: 650, imageUrl: commons("a/a4/Brazilian_coffee_beans.jpg") },
    { id: 6, name: "Starbucks Veranda Blend", roastLevel: "Light", baselineMicrons: 700, imageUrl: commons("6/6d/Beginning_to_end_coffee_beans.jpg") },
    { id: 7, name: "Kimbo Espresso Napoletano", roastLevel: "Dark", baselineMicrons: 280, imageUrl: commons("3/36/Australian_arabica_roasted.jpg") },
    { id: 8, name: "Doncafé Selected", roastLevel: "Medium", baselineMicrons: 600, imageUrl: commons("9/96/Bohnen-ViCAFE.jpg") },
  ],
  // Same ids and values as the grinders Room pre-populates, so the first sync does not duplicate them.
  grinders: [
    { id: 1, modelName: "KINGrinder P2", micronsPerClick: 33 },
    { id: 2, modelName: "Comandante C40", micronsPerClick: 30 },
    { id: 3, modelName: "1Zpresso K-Ultra", micronsPerClick: 20 },
  ],
  brews: [],
};

if (process.argv.includes("--reset") && fs.existsSync(DB_FILE)) fs.unlinkSync(DB_FILE);

let db = fs.existsSync(DB_FILE)
  ? JSON.parse(fs.readFileSync(DB_FILE, "utf8"))
  : structuredClone(SEED);

const save = () => fs.writeFileSync(DB_FILE, JSON.stringify(db, null, 2));
const nextId = (list) => list.reduce((max, item) => Math.max(max, item.id), 0) + 1;

// Catalog items (beans, grinders) are matched by their name, not by the phone's local id:
// two phones can both create "bean #9" offline, but "Kimbo Espresso Napoletano" means one bean.
function upsertByName(list, nameKey, body) {
  const name = String(body[nameKey] ?? "").trim();
  if (!name) return null;
  const existing = list.find((item) => item[nameKey].toLowerCase() === name.toLowerCase());
  const { id: _ignoredClientId, ...fields } = body;
  if (existing) {
    Object.assign(existing, fields, { [nameKey]: existing[nameKey] });
    return existing;
  }
  const created = { ...fields, id: nextId(list), [nameKey]: name };
  list.push(created);
  return created;
}

function send(res, status, payload) {
  if (payload === undefined) {
    res.writeHead(status);
    return res.end();
  }
  res.writeHead(status, { "Content-Type": "application/json; charset=utf-8" });
  res.end(JSON.stringify(payload));
}

function readBody(req) {
  return new Promise((resolve, reject) => {
    let raw = "";
    req.on("data", (chunk) => (raw += chunk));
    req.on("end", () => {
      try {
        resolve(raw ? JSON.parse(raw) : {});
      } catch (err) {
        reject(err);
      }
    });
  });
}

const server = http.createServer(async (req, res) => {
  const url = new URL(req.url, `http://${req.headers.host}`);
  const parts = url.pathname.split("/").filter(Boolean); // e.g. ["brews", "7"]
  const [resource, rawId] = parts;
  const id = Number(rawId);
  console.log(`${new Date().toISOString()}  ${req.method} ${url.pathname}`);

  try {
    // GET /beans | /grinders | /brews  -> full list
    if (req.method === "GET" && parts.length === 1 && db[resource]) {
      return send(res, 200, db[resource]);
    }

    // POST /beans  and  POST /grinders  -> create or update by name, returns the stored item (with server id)
    if (req.method === "POST" && parts.length === 1 && (resource === "beans" || resource === "grinders")) {
      const nameKey = resource === "beans" ? "name" : "modelName";
      const stored = upsertByName(db[resource], nameKey, await readBody(req));
      if (!stored) return send(res, 400, { error: `${nameKey} is required` });
      save();
      return send(res, 200, stored);
    }

    // PUT /brews/{id}  -> create or replace the brew with that id (idempotent, safe to retry)
    if (req.method === "PUT" && resource === "brews" && parts.length === 2 && id > 0) {
      const brew = { ...(await readBody(req)), id };
      const index = db.brews.findIndex((b) => b.id === id);
      if (index >= 0) db.brews[index] = brew;
      else db.brews.push(brew);
      save();
      return send(res, 200, brew);
    }

    // DELETE /brews/{id}  -> 204 when deleted, 404 when it was never on the server
    if (req.method === "DELETE" && resource === "brews" && parts.length === 2 && id > 0) {
      const before = db.brews.length;
      db.brews = db.brews.filter((b) => b.id !== id);
      if (db.brews.length === before) return send(res, 404, { error: "brew not found" });
      save();
      return send(res, 204);
    }

    send(res, 404, { error: "unknown endpoint" });
  } catch (err) {
    send(res, 400, { error: `bad request: ${err.message}` });
  }
});

server.listen(PORT, "0.0.0.0", () => {
  console.log(`BrewLab mock API on http://localhost:${PORT}  (emulator: http://10.0.2.2:${PORT}/)`);
  console.log(`beans=${db.beans.length} grinders=${db.grinders.length} brews=${db.brews.length}  db file: ${DB_FILE}`);
});
