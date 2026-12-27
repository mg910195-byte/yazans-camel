// يظبط مشروع أندرويد بعد "npx cap add android"
const fs = require("fs"), path = require("path");
const A = path.join(__dirname, "android");
const cfg = require("./build.json");

// 1) المانيفست: رقم تطبيق AdMob واتجاه الشاشة.
//    معرّف الإعلانات (AD_ID) موجود عشان إعلانات اللي 13 وأكبر، والأطفال بيتعلّموا "موجه للأطفال" فالمعرّف مش بيتبعت معاهم.
const mf = path.join(A, "app/src/main/AndroidManifest.xml");
let m = fs.readFileSync(mf, "utf8");
if (!m.includes("xmlns:tools")) m = m.replace("<manifest ", '<manifest xmlns:tools="http://schemas.android.com/tools" ');
if (!m.includes("gms.ads.APPLICATION_ID")) m = m.replace(/<\/application>/, `    <meta-data android:name="com.google.android.gms.ads.APPLICATION_ID" android:value="${cfg.admobAppId}" />
    </application>`);
m = m.replace(/\s*<uses-permission android:name="com.google.android.gms.permission.AD_ID" tools:node="remove" \/>/, "");
m = m.replace(/(<activity[^>]*?android:name="\.MainActivity")/, `$1 android:screenOrientation="${cfg.orientation}"`);
fs.writeFileSync(mf, m);

// 2) مكتبة إعلانات جوجل + رقم النسخة
const bg = path.join(A, "app/build.gradle");
let g = fs.readFileSync(bg, "utf8");
if (!g.includes("play-services-ads")) g = g.replace(/dependencies\s*\{/, "dependencies {\n    implementation 'com.google.android.gms:play-services-ads:24.4.0'");
if (!g.includes("user-messaging-platform")) g = g.replace(/dependencies\s*\{/, "dependencies {\n    implementation 'com.google.android.ump:user-messaging-platform:3.2.0'");
// من غير ضغط الكود (R8): كان بيغيّر أسماء أجزاء Capacitor واللعبة تقفل أول ما تفتح
g = g.replace(/minifyEnabled\s+true/g, "minifyEnabled false").replace(/shrinkResources\s+true/g, "shrinkResources false");
g = g.replace(/versionCode\s+\d+/, "versionCode " + cfg.versionCode).replace(/versionName\s+"[^"]*"/, `versionName "${cfg.versionName}"`);
fs.writeFileSync(bg, g);

// 3) قواعد R8
const pg = path.join(A, "app/proguard-rules.pro");
let pr = fs.existsSync(pg) ? fs.readFileSync(pg, "utf8") : "";
if (!pr.includes("game-keep")) fs.writeFileSync(pg, pr + `
# game-keep
-keep class ${cfg.appId}.** { *; }
-keep class com.google.android.gms.ads.** { *; }
-keep class com.getcapacitor.** { *; }
-keep class com.capacitorjs.** { *; }
-keepattributes *Annotation*,Signature,InnerClasses,EnclosingMethod
`);

// 4) Target SDK 36 على الأقل (شرط جوجل بلاي)
const vg = path.join(A, "variables.gradle");
let v = fs.readFileSync(vg, "utf8");
v = v.replace(/(compileSdkVersion|targetSdkVersion)\s*=\s*(\d+)/g, (s, k, n) => `${k} = ${Math.max(+n, 36)}`);
fs.writeFileSync(vg, v);

// 5) الأيقونات وشاشة البداية
const res = path.join(A, "app/src/main/res");
const any = path.join(res, "mipmap-anydpi-v26");
if (fs.existsSync(any)) fs.rmSync(any, { recursive: true });
const src = path.join(__dirname, "res");
for (const d of fs.readdirSync(src)) {
  fs.mkdirSync(path.join(res, d), { recursive: true });
  for (const f of fs.readdirSync(path.join(src, d))) fs.copyFileSync(path.join(src, d, f), path.join(res, d, f));
}
const splash = path.join(src, "drawable/splash.png");
for (const d of fs.readdirSync(res)) { const f = path.join(res, d, "splash.png"); if (d !== "drawable" && fs.existsSync(f)) fs.copyFileSync(splash, f); }

// 6) كود الجافا
const jdir = path.join(A, "app/src/main/java", ...cfg.appId.split("."));
fs.mkdirSync(jdir, { recursive: true });
for (const f of fs.readdirSync(path.join(__dirname, "java"))) fs.copyFileSync(path.join(__dirname, "java", f), path.join(jdir, f));
console.log("patched:", cfg.appId, cfg.versionName, cfg.versionCode, v.match(/targetSdkVersion\s*=\s*\d+/)[0]);
