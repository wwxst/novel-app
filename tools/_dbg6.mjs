import { execFileSync } from "node:child_process";
const MM = "D:\\Program Files\\Netease\\MuMu\\nx_main\\MuMuManager.exe";
for (const cmd of [
  "base64 -w0 /sdcard/__cap.png; echo END",
  "base64 /sdcard/__cap.png; echo END",
]) {
  try {
    const t0 = Date.now();
    const s = execFileSync(MM, ["sh","-v","0","-c",cmd], {encoding:"utf8", maxBuffer: 1<<28});
    console.log(JSON.stringify(cmd.slice(0,30)), "len", s.length, "ms", Date.now()-t0, "tail", JSON.stringify(s.slice(-20)));
  } catch(e) { console.log("ERR", e.status, e.message.slice(0,120)); }
}
