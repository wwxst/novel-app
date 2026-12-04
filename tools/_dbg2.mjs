import { execFileSync } from "node:child_process";
const MM = "D:\\Program Files\\Netease\\MuMu\\nx_main\\MuMuManager.exe";
for (const n of [16384, 65536, 131072, 262144, 524288, 1048576]) {
  try {
    const s = execFileSync(MM, ["sh","-v","0","-c",`head -c ${n} /sdcard/__cap.png | base64 -w0`], {encoding:"utf8", maxBuffer: 1<<27});
    console.log(n, "->", s.trim().length);
  } catch(e) { console.log(n, "ERR", e.status, e.message.slice(0,80)); }
}
