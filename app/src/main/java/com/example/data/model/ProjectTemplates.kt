package com.example.data.model

object ProjectTemplates {
    val all: List<TemplateSpec> by lazy {
        listOf(
            blankHtml(),
            htmlCssJs(),
            portfolioSite(),
            multiPageWebsite(),
            modularNotesApp(),
            docsPortalSite(),
            landingPage(),
            responsiveWebsite(),
            loginPage(),
            dashboardUi(),
            bootstrapStarter(),
            tailwindStarter()
        )
    }

    fun findById(id: String): TemplateSpec = all.firstOrNull { it.id == id } ?: blankHtml()

    private fun blankHtml() = TemplateSpec(
        id = "blank",
        title = "Blank HTML",
        subtitle = "Clean single-file HTML5 canvas",
        category = "Starter",
        mode = ProjectMode.SINGLE_FILE,
        files = mapOf(
            "index.html" to """
<!DOCTYPE html>
<html lang="en">
<head>
  <meta charset="UTF-8" />
  <meta name="viewport" content="width=device-width, initial-scale=1.0" />
  <title>Untitled Page</title>
  <style>
    body {
      margin: 0;
      min-height: 100vh;
      display: grid;
      place-items: center;
      font-family: system-ui, -apple-system, sans-serif;
      background: linear-gradient(135deg, #0b1222, #162447);
      color: #f1f5f9;
    }
    .card {
      padding: 28px 32px;
      border-radius: 20px;
      background: rgba(255, 255, 255, 0.08);
      border: 1px solid rgba(255, 255, 255, 0.16);
      text-align: center;
    }
  </style>
</head>
<body>
  <main class="card">
    <h1>Hello, HTML Studio</h1>
    <p>Start editing to see live changes instantly.</p>
  </main>
</body>
</html>
""".trimIndent()
        )
    )

    private fun htmlCssJs() = TemplateSpec(
        id = "web_trio",
        title = "HTML + CSS + JS",
        subtitle = "Structured multi-file starter with interactive JS",
        category = "Starter",
        mode = ProjectMode.MULTI_FILE,
        files = mapOf(
            "index.html" to """
<!DOCTYPE html>
<html lang="en">
<head>
  <meta charset="UTF-8" />
  <meta name="viewport" content="width=device-width, initial-scale=1.0" />
  <title>Web Trio App</title>
  <link rel="stylesheet" href="css/style.css" />
</head>
<body>
  <main class="glass-card">
    <span class="badge">Offline Ready</span>
    <h1>Interactive Counter</h1>
    <p class="subtitle">Multi-file HTML, CSS &amp; JavaScript working cleanly together.</p>
    <div class="counter" id="count">0</div>
    <div class="actions">
      <button id="decBtn" aria-label="Decrease">−</button>
      <button id="resetBtn" class="ghost">Reset</button>
      <button id="incBtn" class="primary" aria-label="Increase">+</button>
    </div>
  </main>
  <script src="js/app.js"></script>
</body>
</html>
""".trimIndent(),
            "css/style.css" to """
:root {
  color-scheme: dark;
  --accent: #38bdf8;
  --glass: rgba(255, 255, 255, 0.08);
  --border: rgba(255, 255, 255, 0.16);
}
* { box-sizing: border-box; }
body {
  margin: 0;
  min-height: 100vh;
  display: grid;
  place-items: center;
  padding: 24px;
  font-family: system-ui, -apple-system, sans-serif;
  background: radial-gradient(circle at top left, #1e3a8a, #090d16 55%, #0f172a);
  color: #f8fafc;
}
.glass-card {
  width: 100%;
  max-width: 360px;
  padding: 32px 24px;
  border-radius: 26px;
  background: var(--glass);
  border: 1px solid var(--border);
  backdrop-filter: blur(18px);
  text-align: center;
  box-shadow: 0 24px 60px rgba(0, 0, 0, 0.45);
}
.badge {
  display: inline-block;
  padding: 4px 12px;
  border-radius: 999px;
  background: rgba(56, 189, 248, 0.16);
  color: var(--accent);
  font-size: 12px;
  font-weight: 600;
}
h1 { margin: 14px 0 6px; font-size: 24px; }
.subtitle { color: #94a3b8; font-size: 14px; margin: 0 0 24px; }
.counter {
  font-size: 64px;
  font-weight: 700;
  letter-spacing: -0.04em;
  margin-bottom: 24px;
  color: #e0f2fe;
}
.actions { display: flex; gap: 10px; justify-content: center; }
button {
  min-width: 64px;
  height: 46px;
  border-radius: 14px;
  border: 1px solid var(--border);
  background: rgba(255, 255, 255, 0.08);
  color: #fff;
  font-size: 18px;
  font-weight: 600;
  cursor: pointer;
}
button.primary { background: #0a84ff; border-color: #38bdf8; }
button.ghost { font-size: 14px; padding: 0 16px; }
""".trimIndent(),
            "js/app.js" to """
let count = 0;
const countEl = document.getElementById('count');

function render() {
  countEl.textContent = String(count);
  console.log('Counter updated:', count);
}

document.getElementById('incBtn').addEventListener('click', () => {
  count += 1;
  render();
});

document.getElementById('decBtn').addEventListener('click', () => {
  count -= 1;
  render();
});

document.getElementById('resetBtn').addEventListener('click', () => {
  count = 0;
  render();
});

console.info('Web Trio app initialized.');
""".trimIndent(),
            "README.md" to "# Web Trio App\n\nBuilt locally in **HTML Studio**.\n"
        )
    )

    private fun portfolioSite() = TemplateSpec(
        id = "portfolio",
        title = "Portfolio Website",
        subtitle = "Personal showcase with projects & contact",
        category = "Web",
        mode = ProjectMode.MULTI_FILE,
        files = mapOf(
            "index.html" to """
<!DOCTYPE html>
<html lang="en">
<head>
  <meta charset="UTF-8" />
  <meta name="viewport" content="width=device-width, initial-scale=1.0" />
  <title>Aria Chen — Designer &amp; Engineer</title>
  <link rel="stylesheet" href="styles.css" />
</head>
<body>
  <header class="nav">
    <div class="logo">AC.</div>
    <nav>
      <a href="#work">Work</a>
      <a href="#about">About</a>
      <a href="#contact">Contact</a>
    </nav>
  </header>
  <section class="hero">
    <p class="eyebrow">Creative Developer</p>
    <h1>Crafting calm, tactile interfaces for the modern web.</h1>
    <a class="cta" href="#work">Explore selected work</a>
  </section>
  <section id="work" class="grid">
    <article class="project">
      <div class="swatch s1"></div>
      <h3>Prism Notes</h3>
      <p>Fast offline markdown workspace with glass surfaces.</p>
    </article>
    <article class="project">
      <div class="swatch s2"></div>
      <h3>Orbit Weather</h3>
      <p>Hyper-local radar and atmospheric visualizations.</p>
    </article>
    <article class="project">
      <div class="swatch s3"></div>
      <h3>Cadence Audio</h3>
      <p>Minimalist spatial synthesizer built with Web Audio.</p>
    </article>
  </section>
  <section id="about" class="about">
    <h2>About</h2>
    <p>Based in Seattle, focused on design systems, accessibility, and resilient front-end architecture.</p>
  </section>
  <footer id="contact">
    <button id="copyEmail">Copy Email Address</button>
    <p class="hint" id="status"></p>
  </footer>
  <script src="script.js"></script>
</body>
</html>
""".trimIndent(),
            "styles.css" to """
* { box-sizing: border-box; }
body {
  margin: 0;
  font-family: system-ui, -apple-system, sans-serif;
  background: #080c16;
  color: #e2e8f0;
  line-height: 1.6;
}
.nav {
  display: flex;
  justify-content: space-between;
  align-items: center;
  padding: 20px 24px;
  position: sticky;
  top: 0;
  background: rgba(8, 12, 22, 0.78);
  backdrop-filter: blur(12px);
  border-bottom: 1px solid rgba(255,255,255,0.08);
}
.logo { font-weight: 800; font-size: 20px; color: #38bdf8; }
nav a { color: #cbd5e1; text-decoration: none; margin-left: 16px; font-size: 14px; }
.hero { padding: 56px 24px 36px; max-width: 720px; }
.eyebrow { color: #38bdf8; text-transform: uppercase; letter-spacing: 0.12em; font-size: 12px; }
h1 { font-size: clamp(28px, 6vw, 48px); line-height: 1.12; margin: 12px 0 24px; }
.cta {
  display: inline-block;
  padding: 12px 22px;
  border-radius: 999px;
  background: #0a84ff;
  color: #fff;
  text-decoration: none;
  font-weight: 600;
}
.grid { display: grid; grid-template-columns: repeat(auto-fit, minmax(220px, 1fr)); gap: 16px; padding: 24px; }
.project {
  padding: 16px;
  border-radius: 20px;
  background: rgba(255,255,255,0.05);
  border: 1px solid rgba(255,255,255,0.1);
}
.swatch { height: 110px; border-radius: 14px; margin-bottom: 12px; }
.s1 { background: linear-gradient(135deg, #2563eb, #06b6d4); }
.s2 { background: linear-gradient(135deg, #7c3aed, #ec4899); }
.s3 { background: linear-gradient(135deg, #059669, #10b981); }
.about, footer { padding: 24px; }
button {
  padding: 12px 20px;
  border-radius: 12px;
  border: 1px solid rgba(255,255,255,0.18);
  background: rgba(255,255,255,0.08);
  color: #fff;
  font-weight: 600;
  cursor: pointer;
}
.hint { color: #38bdf8; font-size: 13px; }
""".trimIndent(),
            "script.js" to """
document.getElementById('copyEmail').addEventListener('click', () => {
  const status = document.getElementById('status');
  status.textContent = 'Email ready: hello@ariachen.dev';
  console.log('Contact button pressed');
});
""".trimIndent()
        )
    )

    private fun landingPage() = TemplateSpec(
        id = "landing",
        title = "Landing Page",
        subtitle = "High-contrast product launch & feature grid",
        category = "Web",
        mode = ProjectMode.MULTI_FILE,
        files = mapOf(
            "index.html" to """
<!DOCTYPE html>
<html lang="en">
<head>
  <meta charset="UTF-8" />
  <meta name="viewport" content="width=device-width, initial-scale=1.0" />
  <title>Aurora Sync — Product Launch</title>
  <link rel="stylesheet" href="css/landing.css" />
</head>
<body>
  <main class="container">
    <section class="hero">
      <div class="pill">v2.4 Now Available</div>
      <h1>Build faster with glassmorphic clarity.</h1>
      <p>Zero clutter, offline reliability, and instant live previews for creative teams.</p>
      <form id="waitlist" class="form">
        <input type="email" id="email" placeholder="you@studio.com" aria-label="Email address" required />
        <button type="submit">Join Early Access</button>
      </form>
      <p id="feedback" class="feedback"></p>
    </section>
    <section class="features">
      <div class="feat"><h3>Instant Preview</h3><p>See every keystroke reflected in milliseconds.</p></div>
      <div class="feat"><h3>Offline Core</h3><p>Work seamlessly on flights or trains without Wi-Fi.</p></div>
      <div class="feat"><h3>Clean Exports</h3><p>Package full ZIP archives preserving paths.</p></div>
    </section>
  </main>
  <script src="js/landing.js"></script>
</body>
</html>
""".trimIndent(),
            "css/landing.css" to """
* { box-sizing: border-box; }
body {
  margin: 0;
  font-family: system-ui, -apple-system, sans-serif;
  background: radial-gradient(circle at 20% 0%, #312e81, #090d16 55%);
  color: #f8fafc;
  min-height: 100vh;
}
.container { max-width: 820px; margin: 0 auto; padding: 48px 20px; }
.hero { text-align: center; padding: 36px 0; }
.pill {
  display: inline-block;
  padding: 6px 14px;
  border-radius: 999px;
  background: rgba(94, 92, 230, 0.25);
  border: 1px solid rgba(165, 180, 252, 0.35);
  font-size: 12px;
  font-weight: 600;
}
h1 { font-size: clamp(30px, 6vw, 52px); line-height: 1.08; margin: 18px 0 12px; }
p { color: #94a3b8; font-size: 16px; }
.form { display: flex; flex-wrap: wrap; gap: 10px; justify-content: center; margin-top: 24px; }
input {
  padding: 12px 16px;
  min-width: 220px;
  border-radius: 12px;
  border: 1px solid rgba(255,255,255,0.18);
  background: rgba(255,255,255,0.08);
  color: #fff;
}
button {
  padding: 12px 20px;
  border-radius: 12px;
  border: none;
  background: #0a84ff;
  color: #fff;
  font-weight: 600;
  cursor: pointer;
}
.feedback { color: #4ade80; min-height: 22px; font-size: 14px; }
.features { display: grid; grid-template-columns: repeat(auto-fit, minmax(210px, 1fr)); gap: 14px; margin-top: 32px; }
.feat {
  padding: 20px;
  border-radius: 18px;
  background: rgba(255,255,255,0.06);
  border: 1px solid rgba(255,255,255,0.12);
}
.feat h3 { margin: 0 0 6px; font-size: 17px; }
.feat p { margin: 0; font-size: 14px; }
""".trimIndent(),
            "js/landing.js" to """
document.getElementById('waitlist').addEventListener('submit', (e) => {
  e.preventDefault();
  const email = document.getElementById('email').value.trim();
  document.getElementById('feedback').textContent = `Thanks! Reserved preview invite for ${'$'}{email}.`;
  console.log('Waitlist signup:', email);
});
""".trimIndent()
        )
    )

    private fun responsiveWebsite() = TemplateSpec(
        id = "responsive",
        title = "Responsive Website",
        subtitle = "Adaptive CSS Grid layout with mobile drawer",
        category = "Web",
        mode = ProjectMode.MULTI_FILE,
        files = mapOf(
            "index.html" to """
<!DOCTYPE html>
<html lang="en">
<head>
  <meta charset="UTF-8" />
  <meta name="viewport" content="width=device-width, initial-scale=1.0" />
  <title>Nordic Journal</title>
  <link rel="stylesheet" href="css/layout.css" />
</head>
<body>
  <header class="topbar">
    <strong>Nordic Journal</strong>
    <button id="menuBtn" aria-label="Toggle menu">Menu</button>
    <nav id="nav">
      <a href="#">Essays</a>
      <a href="#">Design</a>
      <a href="#">Code</a>
    </nav>
  </header>
  <div class="layout">
    <main class="feed">
      <article class="post"><h2>Typography on small screens</h2><p>Fluid type scales with clamp() adapt naturally between mobile, tablet, and desktop viewports.</p></article>
      <article class="post"><h2>CSS Grid without media bloat</h2><p>Use auto-fit and minmax() for effortlessly responsive cards that never overflow.</p></article>
    </main>
    <aside class="sidebar">
      <h3>Topics</h3>
      <ul><li>Layout</li><li>Accessibility</li><li>Motion</li><li>Performance</li></ul>
    </aside>
  </div>
  <script>
    document.getElementById('menuBtn').addEventListener('click', () => {
      document.getElementById('nav').classList.toggle('open');
    });
  </script>
</body>
</html>
""".trimIndent(),
            "css/layout.css" to """
* { box-sizing: border-box; }
body { margin: 0; font-family: system-ui, sans-serif; background: #f4f7fb; color: #0f172a; }
.topbar {
  display: flex; align-items: center; justify-content: space-between; flex-wrap: wrap;
  padding: 16px 20px; background: #fff; border-bottom: 1px solid #e2e8f0;
}
nav { display: flex; gap: 16px; }
nav a { color: #334155; text-decoration: none; font-weight: 500; }
#menuBtn { display: none; padding: 8px 12px; border-radius: 8px; border: 1px solid #cbd5e1; background: #fff; }
.layout { display: grid; grid-template-columns: 2fr 1fr; gap: 20px; max-width: 960px; margin: 24px auto; padding: 0 16px; }
.post, .sidebar { background: #fff; border-radius: 16px; padding: 20px; border: 1px solid #e2e8f0; margin-bottom: 16px; }
@media (max-width: 680px) {
  .layout { grid-template-columns: 1fr; }
  #menuBtn { display: inline-block; }
  nav { display: none; width: 100%; flex-direction: column; margin-top: 12px; }
  nav.open { display: flex; }
}
""".trimIndent()
        )
    )

    private fun loginPage() = TemplateSpec(
        id = "login",
        title = "Login Page",
        subtitle = "Frosted glass authentication card & validation",
        category = "UI",
        mode = ProjectMode.MULTI_FILE,
        files = mapOf(
            "index.html" to """
<!DOCTYPE html>
<html lang="en">
<head>
  <meta charset="UTF-8" />
  <meta name="viewport" content="width=device-width, initial-scale=1.0" />
  <title>Sign In — Prism</title>
  <link rel="stylesheet" href="auth.css" />
</head>
<body>
  <main class="card">
    <h1>Welcome back</h1>
    <p>Sign in to continue to your workspace.</p>
    <form id="loginForm">
      <label for="email">Email</label>
      <input id="email" type="email" placeholder="alex@example.com" required />
      <label for="pw">Password</label>
      <input id="pw" type="password" placeholder="••••••••" minlength="6" required />
      <button type="submit">Sign In</button>
      <div id="msg" class="msg"></div>
    </form>
  </main>
  <script>
    document.getElementById('loginForm').addEventListener('submit', (e) => {
      e.preventDefault();
      const email = document.getElementById('email').value;
      document.getElementById('msg').textContent = 'Form validated locally for ' + email;
      console.log('Validated login form locally.');
    });
  </script>
</body>
</html>
""".trimIndent(),
            "auth.css" to """
* { box-sizing: border-box; }
body {
  margin: 0; min-height: 100vh; display: grid; place-items: center; padding: 20px;
  font-family: system-ui, -apple-system, sans-serif;
  background: linear-gradient(145deg, #090d16, #172554 55%, #0f172a);
  color: #f1f5f9;
}
.card {
  width: 100%; max-width: 360px; padding: 32px 24px; border-radius: 26px;
  background: rgba(255,255,255,0.09); border: 1px solid rgba(255,255,255,0.18);
  backdrop-filter: blur(20px); box-shadow: 0 24px 54px rgba(0,0,0,0.45);
}
h1 { margin: 0 0 6px; font-size: 24px; }
p { margin: 0 0 22px; color: #94a3b8; font-size: 14px; }
label { display: block; font-size: 13px; margin: 12px 0 6px; color: #cbd5e1; }
input {
  width: 100%; padding: 12px 14px; border-radius: 12px;
  border: 1px solid rgba(255,255,255,0.18); background: rgba(15,23,42,0.65); color: #fff;
}
button {
  width: 100%; margin-top: 20px; padding: 13px; border-radius: 12px; border: none;
  background: #0a84ff; color: #fff; font-weight: 700; cursor: pointer;
}
.msg { margin-top: 12px; font-size: 13px; color: #38bdf8; text-align: center; }
""".trimIndent()
        )
    )

    private fun dashboardUi() = TemplateSpec(
        id = "dashboard",
        title = "Dashboard UI",
        subtitle = "KPI cards, live sparkbar chart & dark theme",
        category = "UI",
        mode = ProjectMode.MULTI_FILE,
        files = mapOf(
            "index.html" to """
<!DOCTYPE html>
<html lang="en">
<head>
  <meta charset="UTF-8" />
  <meta name="viewport" content="width=device-width, initial-scale=1.0" />
  <title>Analytics Dashboard</title>
  <link rel="stylesheet" href="dash.css" />
</head>
<body>
  <header>
    <h1>Overview</h1>
    <button id="refreshBtn">Refresh Metrics</button>
  </header>
  <section class="kpis">
    <div class="kpi"><span>Sessions</span><strong id="k1">12,480</strong></div>
    <div class="kpi"><span>Conversion</span><strong id="k2">4.8%</strong></div>
    <div class="kpi"><span>Latency</span><strong id="k3">42ms</strong></div>
  </section>
  <section class="chart-card">
    <h2>Weekly Traffic</h2>
    <div class="bars" id="bars"></div>
  </section>
  <script src="dash.js"></script>
</body>
</html>
""".trimIndent(),
            "dash.css" to """
* { box-sizing: border-box; }
body { margin: 0; padding: 20px; font-family: system-ui, sans-serif; background: #090d16; color: #f8fafc; }
header { display: flex; justify-content: space-between; align-items: center; margin-bottom: 18px; }
h1 { margin: 0; font-size: 24px; }
button { padding: 10px 14px; border-radius: 10px; border: 1px solid rgba(255,255,255,0.16); background: rgba(10,132,255,0.22); color: #7dd3fc; font-weight: 600; cursor: pointer; }
.kpis { display: grid; grid-template-columns: repeat(auto-fit, minmax(120px, 1fr)); gap: 12px; margin-bottom: 18px; }
.kpi, .chart-card { padding: 18px; border-radius: 18px; background: rgba(255,255,255,0.06); border: 1px solid rgba(255,255,255,0.12); }
.kpi span { display: block; font-size: 12px; color: #94a3b8; }
.kpi strong { font-size: 24px; margin-top: 6px; display: block; }
.bars { display: flex; align-items: flex-end; gap: 10px; height: 150px; padding-top: 12px; }
.bar { flex: 1; border-radius: 8px 8px 4px 4px; background: linear-gradient(180deg, #38bdf8, #2563eb); transition: height 280ms ease; }
""".trimIndent(),
            "dash.js" to """
const barsEl = document.getElementById('bars');
function renderBars(vals) {
  barsEl.innerHTML = vals.map(v => `<div class="bar" style="height:${'$'}{v}%"></div>`).join('');
}
renderBars([38, 62, 54, 86, 72, 94, 68]);
document.getElementById('refreshBtn').addEventListener('click', () => {
  const vals = Array.from({length: 7}, () => 25 + Math.floor(Math.random() * 72));
  renderBars(vals);
  console.log('Dashboard bars refreshed:', vals);
});
""".trimIndent()
        )
    )

    private fun bootstrapStarter() = TemplateSpec(
        id = "bootstrap",
        title = "Bootstrap Starter",
        subtitle = "Bootstrap 5 layout (CDN requires internet)",
        category = "Frameworks",
        mode = ProjectMode.SINGLE_FILE,
        usesCdn = true,
        files = mapOf(
            "index.html" to """
<!DOCTYPE html>
<html lang="en">
<head>
  <meta charset="UTF-8" />
  <meta name="viewport" content="width=device-width, initial-scale=1.0" />
  <title>Bootstrap Starter</title>
  <!-- External CDN requires internet access when previewing -->
  <link href="https://cdn.jsdelivr.net/npm/bootstrap@5.3.3/dist/css/bootstrap.min.css" rel="stylesheet" />
</head>
<body class="bg-dark text-light">
  <div class="container py-5">
    <div class="p-4 p-md-5 rounded-4 bg-secondary bg-opacity-25 border border-secondary">
      <h1 class="display-6 fw-bold">Bootstrap 5 Starter</h1>
      <p class="lead text-info-emphasis">Requires internet access to load the Bootstrap CDN stylesheet.</p>
      <button class="btn btn-primary" onclick="console.log('Bootstrap CTA clicked')">Get Started</button>
    </div>
  </div>
</body>
</html>
""".trimIndent()
        )
    )

    private fun tailwindStarter() = TemplateSpec(
        id = "tailwind",
        title = "Tailwind Starter",
        subtitle = "Tailwind utility starter (CDN requires internet)",
        category = "Frameworks",
        mode = ProjectMode.SINGLE_FILE,
        usesCdn = true,
        files = mapOf(
            "index.html" to """
<!DOCTYPE html>
<html lang="en">
<head>
  <meta charset="UTF-8" />
  <meta name="viewport" content="width=device-width, initial-scale=1.0" />
  <title>Tailwind Starter</title>
  <!-- External CDN requires internet access when previewing -->
  <script src="https://cdn.tailwindcss.com"></script>
</head>
<body class="min-h-screen bg-slate-950 text-slate-100 flex items-center justify-center p-6">
  <main class="max-w-md w-full rounded-3xl bg-white/10 border border-white/20 p-8 shadow-2xl">
    <span class="text-xs uppercase tracking-widest text-sky-400 font-semibold">Tailwind CDN</span>
    <h1 class="text-3xl font-bold mt-2">Utility-First Starter</h1>
    <p class="text-slate-300 mt-2 text-sm">External CDN script requires an active internet connection. Local CSS works 100% offline.</p>
    <button onclick="console.log('Tailwind button clicked')" class="mt-6 w-full py-3 rounded-xl bg-sky-500 hover:bg-sky-400 font-semibold text-white">Test Console Log</button>
  </main>
</body>
</html>
""".trimIndent()
        )
    )

    private fun multiPageWebsite() = TemplateSpec(
        id = "multi_page",
        title = "Multi-Page Website",
        subtitle = "3 linked HTML pages, shared CSS, JS & JSON data",
        category = "Web",
        mode = ProjectMode.MULTI_FILE,
        files = mapOf(
            "index.html" to """
<!DOCTYPE html>
<html lang="en">
<head>
  <meta charset="UTF-8" />
  <meta name="viewport" content="width=device-width, initial-scale=1.0" />
  <title>Multi-Page Demo — Home</title>
  <link rel="stylesheet" href="css/theme.css" />
</head>
<body>
  <header class="topbar">
    <a class="brand" href="index.html">Nova Studio</a>
    <nav class="nav" aria-label="Main navigation">
      <a href="index.html">Home</a>
      <a href="about.html">About</a>
      <a href="contact.html">Contact</a>
    </nav>
  </header>

  <main class="container">
    <section class="hero card">
      <span class="pill" id="siteVersion">Multi-File Demo</span>
      <h1 id="siteName">Multi-Page Web Starter</h1>
      <p id="siteTagline">Navigate seamlessly between HTML pages sharing one stylesheet, script, and JSON config.</p>
      <div class="btn-row">
        <a class="btn primary" href="about.html">Explore About Page</a>
        <a class="btn ghost" href="contact.html">Open Contact Form</a>
      </div>
    </section>

    <section class="grid">
      <article class="card">
        <h2>3 HTML Pages</h2>
        <p>Switch tabs between <code>index.html</code>, <code>about.html</code>, and <code>contact.html</code>.</p>
      </article>
      <article class="card">
        <h2>Shared Assets</h2>
        <p>Every page loads <code>css/theme.css</code>, <code>js/nav.js</code>, and <code>data/site.json</code>.</p>
      </article>
    </section>
  </main>

  <footer class="footer" id="siteFooter">Built offline with HTML Studio</footer>
  <script src="js/nav.js"></script>
</body>
</html>
""".trimIndent(),
            "about.html" to """
<!DOCTYPE html>
<html lang="en">
<head>
  <meta charset="UTF-8" />
  <meta name="viewport" content="width=device-width, initial-scale=1.0" />
  <title>Multi-Page Demo — About</title>
  <link rel="stylesheet" href="css/theme.css" />
</head>
<body>
  <header class="topbar">
    <a class="brand" href="index.html">Nova Studio</a>
    <nav class="nav" aria-label="Main navigation">
      <a href="index.html">Home</a>
      <a href="about.html">About</a>
      <a href="contact.html">Contact</a>
    </nav>
  </header>

  <main class="container">
    <section class="card">
      <span class="pill">Page 2 of 3</span>
      <h1>About This Architecture</h1>
      <p>Multi-page websites keep navigation, design tokens, and data decoupled across clean folders.</p>
      <ul class="checklist" id="highlightsList">
        <li>Semantic HTML5 landmarks across every route</li>
        <li>Single shared CSS theme file</li>
        <li>Dynamic JSON hydration via <code>fetch('data/site.json')</code></li>
      </ul>
      <div class="btn-row">
        <a class="btn ghost" href="index.html">← Back Home</a>
        <a class="btn primary" href="contact.html">Contact Us →</a>
      </div>
    </section>
  </main>

  <footer class="footer" id="siteFooter">Built offline with HTML Studio</footer>
  <script src="js/nav.js"></script>
</body>
</html>
""".trimIndent(),
            "contact.html" to """
<!DOCTYPE html>
<html lang="en">
<head>
  <meta charset="UTF-8" />
  <meta name="viewport" content="width=device-width, initial-scale=1.0" />
  <title>Multi-Page Demo — Contact</title>
  <link rel="stylesheet" href="css/theme.css" />
</head>
<body>
  <header class="topbar">
    <a class="brand" href="index.html">Nova Studio</a>
    <nav class="nav" aria-label="Main navigation">
      <a href="index.html">Home</a>
      <a href="about.html">About</a>
      <a href="contact.html">Contact</a>
    </nav>
  </header>

  <main class="container">
    <section class="card">
      <span class="pill">Page 3 of 3</span>
      <h1>Send a Message</h1>
      <form id="contactForm" class="stack">
        <label>
          <span>Your Name</span>
          <input id="senderName" type="text" required placeholder="Alex Rahman" />
        </label>
        <label>
          <span>Message</span>
          <textarea id="senderMsg" rows="4" required placeholder="Testing multi-page form submission..."></textarea>
        </label>
        <button class="btn primary" type="submit">Send Message</button>
      </form>
      <p id="formStatus" class="status" role="status"></p>
    </section>
  </main>

  <footer class="footer" id="siteFooter">Built offline with HTML Studio</footer>
  <script src="js/nav.js"></script>
</body>
</html>
""".trimIndent(),
            "css/theme.css" to """
:root {
  --bg: #0b1120;
  --surface: rgba(255, 255, 255, 0.06);
  --border: rgba(255, 255, 255, 0.14);
  --text: #f8fafc;
  --muted: #94a3b8;
  --accent: #38bdf8;
}
* { box-sizing: border-box; }
body {
  margin: 0;
  min-height: 100vh;
  display: flex;
  flex-direction: column;
  font-family: system-ui, -apple-system, sans-serif;
  background: radial-gradient(circle at top right, #1e3a8a 0%, var(--bg) 55%);
  color: var(--text);
}
.topbar {
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: 12px;
  padding: 14px 20px;
  border-bottom: 1px solid var(--border);
  background: rgba(15, 23, 42, 0.72);
  backdrop-filter: blur(12px);
}
.brand {
  color: var(--text);
  font-weight: 800;
  text-decoration: none;
  font-size: 17px;
}
.nav { display: flex; gap: 6px; }
.nav a {
  color: var(--muted);
  text-decoration: none;
  padding: 7px 12px;
  border-radius: 999px;
  font-size: 13px;
  font-weight: 600;
}
.nav a.active {
  color: #082f49;
  background: var(--accent);
}
.container {
  flex: 1;
  width: 100%;
  max-width: 820px;
  margin: 0 auto;
  padding: 22px 16px;
  display: flex;
  flex-direction: column;
  gap: 16px;
}
.card {
  padding: 22px;
  border-radius: 20px;
  background: var(--surface);
  border: 1px solid var(--border);
}
.grid {
  display: grid;
  grid-template-columns: repeat(auto-fit, minmax(220px, 1fr));
  gap: 14px;
}
.pill {
  display: inline-block;
  padding: 4px 10px;
  border-radius: 999px;
  font-size: 11px;
  font-weight: 700;
  color: #7dd3fc;
  background: rgba(56, 189, 248, 0.16);
}
h1 { margin: 10px 0 8px; font-size: 26px; }
h2 { margin: 0 0 6px; font-size: 18px; }
p { margin: 0 0 12px; color: var(--muted); line-height: 1.55; }
code { color: #bae6fd; font-size: 13px; }
.btn-row { display: flex; flex-wrap: wrap; gap: 10px; margin-top: 12px; }
.btn {
  display: inline-block;
  padding: 11px 16px;
  border-radius: 12px;
  font-weight: 700;
  font-size: 14px;
  text-decoration: none;
  border: 1px solid var(--border);
  cursor: pointer;
}
.btn.primary { background: var(--accent); color: #082f49; border-color: transparent; }
.btn.ghost { background: transparent; color: var(--text); }
.checklist { margin: 0 0 14px; padding-left: 20px; color: var(--muted); line-height: 1.7; }
.stack { display: flex; flex-direction: column; gap: 12px; }
label span { display: block; font-size: 13px; color: var(--muted); margin-bottom: 6px; }
input, textarea {
  width: 100%;
  padding: 11px 12px;
  border-radius: 12px;
  border: 1px solid var(--border);
  background: rgba(15, 23, 42, 0.8);
  color: var(--text);
  font: inherit;
}
.status { margin-top: 10px; color: #4ade80; font-weight: 600; min-height: 20px; }
.footer { text-align: center; padding: 16px; font-size: 12px; color: var(--muted); border-top: 1px solid var(--border); }
""".trimIndent(),
            "js/nav.js" to """
(function () {
  const current = (location.pathname.split('/').pop() || 'index.html').toLowerCase();
  document.querySelectorAll('.nav a').forEach((link) => {
    const href = (link.getAttribute('href') || '').toLowerCase();
    if (href === current) {
      link.classList.add('active');
    }
  });

  fetch('data/site.json')
    .then((res) => (res.ok ? res.json() : null))
    .then((data) => {
      if (!data) return;
      const ver = document.getElementById('siteVersion');
      const name = document.getElementById('siteName');
      const tagline = document.getElementById('siteTagline');
      const footer = document.getElementById('siteFooter');
      if (ver && data.version) ver.textContent = 'v' + data.version + ' • Multi-Page Demo';
      if (name && data.title) name.textContent = data.title;
      if (tagline && data.tagline) tagline.textContent = data.tagline;
      if (footer && data.footer) footer.textContent = data.footer;
    })
    .catch((err) => console.warn('Could not load site.json:', err));

  const form = document.getElementById('contactForm');
  if (form) {
    form.addEventListener('submit', (e) => {
      e.preventDefault();
      const sender = document.getElementById('senderName').value.trim();
      const status = document.getElementById('formStatus');
      status.textContent = 'Thanks, ' + sender + '! Message captured offline.';
      console.log('Contact form submitted by:', sender);
      form.reset();
    });
  }
})();
""".trimIndent(),
            "data/site.json" to """
{
  "title": "Nova Multi-Page Starter",
  "version": "1.0",
  "tagline": "Edit HTML, CSS, JS, and JSON in separate tabs and watch Live Preview update together.",
  "footer": "Nova Studio • Offline Multi-File Architecture"
}
""".trimIndent()
        )
    )

    private fun modularNotesApp() = TemplateSpec(
        id = "notes_multi",
        title = "Notes App (Multi-File)",
        subtitle = "Modular HTML + CSS + 3 separated JS files",
        category = "UI",
        mode = ProjectMode.MULTI_FILE,
        files = mapOf(
            "index.html" to """
<!DOCTYPE html>
<html lang="en">
<head>
  <meta charset="UTF-8" />
  <meta name="viewport" content="width=device-width, initial-scale=1.0" />
  <title>Modular Notes App</title>
  <link rel="stylesheet" href="css/app.css" />
</head>
<body>
  <main class="shell">
    <header class="head">
      <div>
        <span class="badge">5-File Modular App</span>
        <h1>Quick Notes</h1>
      </div>
      <span class="count" id="noteCount">0 notes</span>
    </header>

    <form id="noteForm" class="composer">
      <input id="noteTitle" type="text" required placeholder="Note title..." />
      <select id="noteTag" aria-label="Note category">
        <option value="Work">Work</option>
        <option value="Idea">Idea</option>
        <option value="Todo">Todo</option>
      </select>
      <button type="submit">Add</button>
    </form>

    <div class="filters">
      <input id="searchInput" type="search" placeholder="Filter notes..." />
      <button type="button" class="chip active" data-tag="All">All</button>
      <button type="button" class="chip" data-tag="Work">Work</button>
      <button type="button" class="chip" data-tag="Idea">Idea</button>
      <button type="button" class="chip" data-tag="Todo">Todo</button>
    </div>

    <section id="notesList" class="notes-grid" aria-live="polite"></section>
  </main>

  <script src="js/storage.js"></script>
  <script src="js/ui.js"></script>
  <script src="js/main.js"></script>
</body>
</html>
""".trimIndent(),
            "css/app.css" to """
* { box-sizing: border-box; }
body {
  margin: 0;
  min-height: 100vh;
  padding: 20px 14px;
  font-family: system-ui, -apple-system, sans-serif;
  background: linear-gradient(155deg, #0f172a, #1e1b4b);
  color: #f8fafc;
}
.shell { max-width: 720px; margin: 0 auto; display: flex; flex-direction: column; gap: 14px; }
.head { display: flex; justify-content: space-between; align-items: flex-end; }
.badge { font-size: 11px; font-weight: 700; color: #38bdf8; text-transform: uppercase; letter-spacing: 0.08em; }
h1 { margin: 4px 0 0; font-size: 26px; }
.count { font-size: 13px; color: #cbd5e1; padding: 6px 12px; border-radius: 999px; background: rgba(255,255,255,0.08); }
.composer, .filters { display: flex; flex-wrap: wrap; gap: 8px; }
input, select {
  padding: 10px 12px;
  border-radius: 12px;
  border: 1px solid rgba(255,255,255,0.16);
  background: rgba(15,23,42,0.75);
  color: #f8fafc;
  font: inherit;
}
#noteTitle, #searchInput { flex: 1; min-width: 170px; }
button {
  padding: 10px 16px;
  border-radius: 12px;
  border: 0;
  font-weight: 700;
  background: #38bdf8;
  color: #082f49;
  cursor: pointer;
}
.chip { background: rgba(255,255,255,0.09); color: #cbd5e1; padding: 8px 12px; font-size: 12px; }
.chip.active { background: #38bdf8; color: #082f49; }
.notes-grid { display: grid; grid-template-columns: repeat(auto-fit, minmax(210px, 1fr)); gap: 10px; }
.note-card {
  padding: 14px;
  border-radius: 16px;
  background: rgba(255,255,255,0.07);
  border: 1px solid rgba(255,255,255,0.14);
  display: flex;
  flex-direction: column;
  gap: 8px;
}
.note-top { display: flex; justify-content: space-between; align-items: center; }
.tag { font-size: 11px; font-weight: 700; color: #7dd3fc; }
.del-btn { background: rgba(248,113,113,0.18); color: #fca5a5; padding: 4px 10px; font-size: 12px; border-radius: 8px; }
.empty { color: #94a3b8; text-align: center; padding: 28px; grid-column: 1 / -1; }
""".trimIndent(),
            "js/storage.js" to """
window.NotesStore = (function () {
  const KEY = 'html_studio_notes_demo_v1';
  const defaults = [
    { id: 1, title: 'Edit css/app.css for custom theme', tag: 'Work' },
    { id: 2, title: 'Try adding notes in Live Preview', tag: 'Idea' },
    { id: 3, title: 'Split JS logic into storage, ui, main', tag: 'Todo' }
  ];

  function load() {
    try {
      const raw = localStorage.getItem(KEY);
      if (!raw) return defaults.slice();
      const parsed = JSON.parse(raw);
      return Array.isArray(parsed) ? parsed : defaults.slice();
    } catch (_) {
      return defaults.slice();
    }
  }

  function save(notes) {
    try {
      localStorage.setItem(KEY, JSON.stringify(notes));
    } catch (_) {}
  }

  return {
    getAll: load,
    add: function (title, tag) {
      const notes = load();
      notes.unshift({ id: Date.now(), title: title, tag: tag });
      save(notes);
      return notes;
    },
    remove: function (id) {
      const notes = load().filter((n) => n.id !== id);
      save(notes);
      return notes;
    }
  };
})();
""".trimIndent(),
            "js/ui.js" to """
window.NotesUI = (function () {
  function render(notes, onDelete) {
    const list = document.getElementById('notesList');
    const count = document.getElementById('noteCount');
    count.textContent = notes.length + (notes.length === 1 ? ' note' : ' notes');
    list.textContent = '';

    if (!notes.length) {
      const empty = document.createElement('p');
      empty.className = 'empty';
      empty.textContent = 'No matching notes found.';
      list.appendChild(empty);
      return;
    }

    notes.forEach((note) => {
      const card = document.createElement('article');
      card.className = 'note-card';

      const top = document.createElement('div');
      top.className = 'note-top';

      const tagEl = document.createElement('span');
      tagEl.className = 'tag';
      tagEl.textContent = note.tag;

      const delBtn = document.createElement('button');
      delBtn.type = 'button';
      delBtn.className = 'del-btn';
      delBtn.textContent = 'Delete';
      delBtn.addEventListener('click', () => onDelete(note.id));

      const titleEl = document.createElement('strong');
      titleEl.textContent = note.title;

      top.appendChild(tagEl);
      top.appendChild(delBtn);
      card.appendChild(top);
      card.appendChild(titleEl);
      list.appendChild(card);
    });
  }

  return { render: render };
})();
""".trimIndent(),
            "js/main.js" to """
(function () {
  let activeTag = 'All';
  let query = '';
  let allNotes = window.NotesStore.getAll();

  function refresh() {
    const filtered = allNotes.filter((n) => {
      const tagMatch = activeTag === 'All' || n.tag === activeTag;
      const textMatch = !query || n.title.toLowerCase().includes(query);
      return tagMatch && textMatch;
    });
    window.NotesUI.render(filtered, (id) => {
      allNotes = window.NotesStore.remove(id);
      console.log('Deleted note id:', id);
      refresh();
    });
  }

  document.getElementById('noteForm').addEventListener('submit', (e) => {
    e.preventDefault();
    const input = document.getElementById('noteTitle');
    const tag = document.getElementById('noteTag').value;
    const text = input.value.trim();
    if (!text) return;
    allNotes = window.NotesStore.add(text, tag);
    console.log('Added note:', text, '[' + tag + ']');
    input.value = '';
    refresh();
  });

  document.getElementById('searchInput').addEventListener('input', (e) => {
    query = e.target.value.trim().toLowerCase();
    refresh();
  });

  document.querySelectorAll('.chip').forEach((btn) => {
    btn.addEventListener('click', () => {
      document.querySelectorAll('.chip').forEach((b) => b.classList.remove('active'));
      btn.classList.add('active');
      activeTag = btn.dataset.tag || 'All';
      refresh();
    });
  });

  refresh();
})();
""".trimIndent()
        )
    )

    private fun docsPortalSite() = TemplateSpec(
        id = "docs_portal",
        title = "Docs Portal (Nested)",
        subtitle = "Multi-folder pages/, styles/ & scripts/ structure",
        category = "Web",
        mode = ProjectMode.MULTI_FILE,
        files = mapOf(
            "index.html" to """
<!DOCTYPE html>
<html lang="en">
<head>
  <meta charset="UTF-8" />
  <meta name="viewport" content="width=device-width, initial-scale=1.0" />
  <title>Docs Portal — Overview</title>
  <link rel="stylesheet" href="styles/docs.css" />
</head>
<body>
  <header class="bar">
    <strong>KitDocs</strong>
    <div class="bar-actions">
      <a href="pages/guide.html">Guide</a>
      <a href="pages/api.html">API</a>
      <button id="themeToggle" type="button">Theme</button>
    </div>
  </header>

  <main class="doc-wrap">
    <section class="panel">
      <span class="kicker">Nested Multi-Folder Demo</span>
      <h1>Project Documentation Portal</h1>
      <p>Demonstrates relative paths across folders: <code>pages/guide.html</code>, <code>pages/api.html</code>, <code>styles/docs.css</code>, and <code>scripts/docs.js</code>.</p>
      <div class="links">
        <a class="doc-link" href="pages/guide.html">1. Getting Started Guide →</a>
        <a class="doc-link" href="pages/api.html">2. API Reference →</a>
      </div>
    </section>
  </main>
  <script src="scripts/docs.js"></script>
</body>
</html>
""".trimIndent(),
            "pages/guide.html" to """
<!DOCTYPE html>
<html lang="en">
<head>
  <meta charset="UTF-8" />
  <meta name="viewport" content="width=device-width, initial-scale=1.0" />
  <title>Docs Portal — Guide</title>
  <link rel="stylesheet" href="../styles/docs.css" />
</head>
<body>
  <header class="bar">
    <strong>KitDocs / Guide</strong>
    <div class="bar-actions">
      <a href="../index.html">Overview</a>
      <a href="api.html">API</a>
      <button id="themeToggle" type="button">Theme</button>
    </div>
  </header>

  <main class="doc-wrap">
    <article class="panel">
      <h1>Getting Started</h1>
      <p>Subfolder pages reference shared assets using <code>../styles/docs.css</code> and <code>../scripts/docs.js</code>.</p>
      <div class="code-box">
        <pre><code>&lt;link rel="stylesheet" href="../styles/docs.css" /&gt;</code></pre>
        <button class="copy-btn" type="button" data-copy="&lt;link rel=&quot;stylesheet&quot; href=&quot;../styles/docs.css&quot; /&gt;">Copy</button>
      </div>
      <div class="links">
        <a class="doc-link" href="../index.html">← Overview</a>
        <a class="doc-link" href="api.html">Next: API Reference →</a>
      </div>
    </article>
  </main>
  <script src="../scripts/docs.js"></script>
</body>
</html>
""".trimIndent(),
            "pages/api.html" to """
<!DOCTYPE html>
<html lang="en">
<head>
  <meta charset="UTF-8" />
  <meta name="viewport" content="width=device-width, initial-scale=1.0" />
  <title>Docs Portal — API</title>
  <link rel="stylesheet" href="../styles/docs.css" />
</head>
<body>
  <header class="bar">
    <strong>KitDocs / API</strong>
    <div class="bar-actions">
      <a href="../index.html">Overview</a>
      <a href="guide.html">Guide</a>
      <button id="themeToggle" type="button">Theme</button>
    </div>
  </header>

  <main class="doc-wrap">
    <article class="panel">
      <h1>JavaScript Helpers</h1>
      <p>Shared theme state persists in <code>localStorage</code> across every nested page.</p>
      <div class="code-box">
        <pre><code>console.log('KitDocs ready on', location.pathname);</code></pre>
        <button class="copy-btn" type="button" data-copy="console.log('KitDocs ready on', location.pathname);">Copy</button>
      </div>
      <div class="links">
        <a class="doc-link" href="guide.html">← Guide</a>
        <a class="doc-link" href="../index.html">Overview</a>
      </div>
    </article>
  </main>
  <script src="../scripts/docs.js"></script>
</body>
</html>
""".trimIndent(),
            "styles/docs.css" to """
:root {
  --bg: #f8fafc;
  --card: #ffffff;
  --ink: #0f172a;
  --muted: #475569;
  --border: #e2e8f0;
  --accent: #0284c7;
}
body.dark {
  --bg: #090d16;
  --card: #111827;
  --ink: #f8fafc;
  --muted: #94a3b8;
  --border: rgba(255,255,255,0.12);
  --accent: #38bdf8;
}
* { box-sizing: border-box; }
body { margin: 0; font-family: system-ui, -apple-system, sans-serif; background: var(--bg); color: var(--ink); }
.bar {
  display: flex;
  justify-content: space-between;
  align-items: center;
  padding: 14px 18px;
  border-bottom: 1px solid var(--border);
  background: var(--card);
}
.bar-actions { display: flex; align-items: center; gap: 12px; }
.bar a { color: var(--accent); text-decoration: none; font-weight: 600; font-size: 14px; }
button { padding: 7px 12px; border-radius: 10px; border: 1px solid var(--border); background: var(--bg); color: var(--ink); font-weight: 600; cursor: pointer; }
.doc-wrap { max-width: 760px; margin: 20px auto; padding: 0 16px; }
.panel { padding: 22px; border-radius: 18px; background: var(--card); border: 1px solid var(--border); }
.kicker { font-size: 12px; font-weight: 700; color: var(--accent); text-transform: uppercase; }
h1 { margin: 8px 0; font-size: 24px; }
p { color: var(--muted); line-height: 1.6; }
.code-box {
  display: flex;
  justify-content: space-between;
  align-items: center;
  gap: 10px;
  padding: 12px;
  border-radius: 12px;
  background: #0f172a;
  color: #e2e8f0;
  overflow-x: auto;
  margin: 14px 0;
}
pre { margin: 0; font-size: 13px; }
.links { display: flex; flex-wrap: wrap; gap: 10px; margin-top: 16px; }
.doc-link { padding: 10px 14px; border-radius: 12px; border: 1px solid var(--border); text-decoration: none; color: var(--accent); font-weight: 600; }
""".trimIndent(),
            "scripts/docs.js" to """
(function () {
  const saved = localStorage.getItem('kitdocs_theme');
  if (saved === 'dark') document.body.classList.add('dark');

  const toggle = document.getElementById('themeToggle');
  if (toggle) {
    toggle.addEventListener('click', () => {
      const dark = document.body.classList.toggle('dark');
      localStorage.setItem('kitdocs_theme', dark ? 'dark' : 'light');
      console.log('Docs theme:', dark ? 'dark' : 'light');
    });
  }

  document.querySelectorAll('.copy-btn').forEach((btn) => {
    btn.addEventListener('click', () => {
      const text = btn.getAttribute('data-copy') || '';
      if (navigator.clipboard && navigator.clipboard.writeText) {
        navigator.clipboard.writeText(text).catch(() => {});
      }
      btn.textContent = 'Copied!';
      setTimeout(() => { btn.textContent = 'Copy'; }, 1200);
    });
  });
})();
""".trimIndent()
        )
    )
}
