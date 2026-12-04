import { readFileSync } from "node:fs";
const j = JSON.parse(readFileSync(process.argv[2], "utf8"));
const n = j.data.normalized_result;
for (const [k, v] of Object.entries(n)) {
  if (Array.isArray(v)) console.log(k, "array", v.length, typeof v[0] === "object" && v[0] ? Object.keys(v[0]).join("|") : "");
  else if (v && typeof v === "object") console.log(k, "object", Object.keys(v).join("|"));
  else console.log(k, typeof v, String(v).slice(0, 60));
}
