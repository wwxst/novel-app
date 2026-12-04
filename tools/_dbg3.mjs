import { execFileSync } from "node:child_process";
for (const cmd of ['head -c 100 /sdcard/__cap.png', 'base64 -w0 /sdcard/__cap.png | head -c 100', 'echo hi']) {
  try {
    const s = execFileSync("cmd.exe", ["/d","/c", `"D:\\Program Files\\Netease\\MuMu\\nx_main\\MuMuManager.exe" sh -v 0 -c "${cmd}"`], {encoding:"utf8", maxBuffer: 1<<27});
    console.log(JSON.stringify(cmd), "->", s.trim().length, JSON.stringify(s.slice(0,40)));
  } catch(e) { console.log(JSON.stringify(cmd), "ERR", e.status, e.message.slice(0,120)); }
}
