import { execFileSync } from "node:child_process";
const MM = "D:\\Program Files\\Netease\\MuMu\\nx_main\\MuMuManager.exe";
for (const cmd of [
  "base64 /sdcard/__cap.png | head -c 40",
  "base64 -w0 /sdcard/__cap.png | head -c 40",
  "base64 -w 0 /sdcard/__cap.png | head -c 40",
  "base64 /sdcard/__cap.png | head -c 40 | wc -c",
]) {
  try {
    const s = execFileSync(MM, ["sh","-v","0","-c",cmd], {encoding:"utf8", maxBuffer: 1<<27});
    console.log(JSON.stringify(cmd), "=> len", s.trim().length, JSON.stringify(s.slice(0,50)));
  } catch(e) { console.log(JSON.stringify(cmd), "ERR", e.status, String(e.stderr||'').slice(0,100)); }
}
