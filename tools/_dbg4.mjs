import { execFileSync } from "node:child_process";
const MM = "D:\\Program Files\\Netease\\MuMu\\nx_main\\MuMuManager.exe";
const cases = [
  ["echo a b"],
  ["ls -l /sdcard/__cap.png"],
  ["head -c 8 /sdcard/__cap.png | od -An -tx1"],
  ["cat /sdcard/__cap.png | wc -c"],
  ["id"],
];
for (const [cmd] of cases) {
  try {
    const s = execFileSync(MM, ["sh","-v","0","-c",cmd], {encoding:"utf8", maxBuffer: 1<<27});
    console.log(JSON.stringify(cmd), "=>", JSON.stringify(s.slice(0,60)));
  } catch(e) { console.log(JSON.stringify(cmd), "ERR", e.status, String(e.stderr||'').slice(0,80)); }
}
