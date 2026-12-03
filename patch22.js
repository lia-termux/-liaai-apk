const fs = require('fs');
const P = 'app/src/main/';
function rw(f, fn) {
  const s = fs.readFileSync(f, 'utf8'), n = fn(s);
  if (n === null) { console.log('पहले से लगा है: ' + f); return; }
  fs.writeFileSync(f, n); console.log('✅ ' + f);
}
rw(P + 'AndroidManifest.xml', s => {
  if (s.includes('SET_TIMER')) return null;
  if (!s.includes('</queries>')) { console.log('❌ manifest में </queries> नहीं मिला'); process.exit(1); }
  return s.replace('</queries>', () => '    <intent><action android:name="android.intent.action.SET_TIMER"/></intent>\n    <intent><action android:name="android.intent.action.DIAL"/></intent>\n    <intent><action android:name="android.intent.action.SENDTO"/><data android:scheme="smsto"/></intent>\n    <intent><action android:name="android.intent.action.VIEW"/><data android:scheme="https"/></intent>\n  </queries>');
});
rw(P + 'java/com/nimeshff/lia/MainActivity.kt', s => {
  if (s.includes('LIAN3')) return null;
  const a = 'web.addJavascriptInterface(Bridge2(this, token), "LIAN2")';
  if (!s.includes(a)) { console.log('❌ MainActivity में LIAN2 वाली लाइन नहीं मिली'); process.exit(1); }
  return s.replace(a, () => a + '\n        web.addJavascriptInterface(Bridge3(this, token), "LIAN3")');
});
