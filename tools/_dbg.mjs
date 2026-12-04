import { execFileSync } from "node:child_process";
const MM = "D:\\Program Files\\Netease\\MuMu\\nx_main\\MuMuManager.exe";
try {
  const a = execFileSync(MM, ["sh","-v","0","-c","echo hi"], {encoding:"utf8", maxBuffer: 1<<26});
  console.log("A len", a.length, JSON.stringify(a.slice(0,40)));
  const b = execFileSync(MM, ["sh","-v","0","-c","base64 -w0 /sdcard/__cap.png"], {encoding:"utf8", maxBuffer: 1<<27});
  console.log("B len", b.length, JSON.stringify(b.slice(0,30)));
} catch(e) { console.log("ERR", e.message.slice(0,300), "status", e.status); }
