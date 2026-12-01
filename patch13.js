const fs = require('fs');
const f = 'app/src/main/java/com/nimeshff/lia/BubbleService.kt';
let s = fs.readFileSync(f, 'utf8');
if (s.includes('ScreenService.capture')) { console.log('पहले से लगा है'); process.exit(0); }
const a = 'MotionEvent.ACTION_UP -> { if (!moved) startActivity(openIntent()); true }';
const b = 'MotionEvent.ACTION_UP -> { if (!moved) { if (ScreenService.active) { try { ScreenService.lastShot = ScreenService.capture() } catch (ex: Exception) {} }; startActivity(openIntent().putExtra("bubble", true)) }; true }';
if (!s.includes(a)) { console.log('❌ BubbleService में सही लाइन नहीं मिली'); process.exit(1); }
fs.writeFileSync(f, s.replace(a, () => b)); console.log('✅ BubbleService');
