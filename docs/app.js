/* OmniCalc GitHub Pages — Interactive Demo & Live Release Info */
(() => {
  "use strict";

  const REPO = "mrblue0746-Omni/OmniCalc";
  const RELEASE_API = `https://api.github.com/repos/${REPO}/releases/latest`;
  const FALLBACK_RELEASE = {
    version: "v1.1.2",
    sizeBytes: 1484577,
    date: "Dec 25, 2026",
    url: `https://github.com/${REPO}/releases/download/v1.1.2/OmniCalc.apk`,
    pageUrl: `https://github.com/${REPO}/releases/tag/v1.1.2`,
    sha256: "cbc4d3aca633a15e305b802ca74cec1c23f38fd627b624a4345724729ad1f33f"
  };

  /* ---------- Theme Toggle ---------- */
  const themeBtn = document.getElementById("theme-toggle");
  const root = document.documentElement;

  const setTheme = (mode) => {
    root.setAttribute("data-theme", mode);
    try { localStorage.setItem("omnicalc-theme", mode); } catch (_) {}
    if (themeBtn) {
      themeBtn.setAttribute("aria-label", mode === "light" ? "Switch to dark theme" : "Switch to light theme");
      themeBtn.setAttribute("title", mode === "light" ? "Switch to dark theme" : "Switch to light theme");
      themeBtn.innerHTML = mode === "light"
        ? '<svg width="18" height="18" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2" stroke-linecap="round" stroke-linejoin="round" aria-hidden="true"><path d="M21 12.79A9 9 0 1 1 11.21 3 7 7 0 0 0 21 12.79z"/></svg>'
        : '<svg width="18" height="18" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2" stroke-linecap="round" stroke-linejoin="round" aria-hidden="true"><circle cx="12" cy="12" r="5"/><line x1="12" y1="1" x2="12" y2="3"/><line x1="12" y1="21" x2="12" y2="23"/><line x1="4.22" y1="4.22" x2="5.64" y2="5.64"/><line x1="18.36" y1="18.36" x2="19.78" y2="19.78"/><line x1="1" y1="12" x2="3" y2="12"/><line x1="21" y1="12" x2="23" y2="12"/><line x1="4.22" y1="19.78" x2="5.64" y2="18.36"/><line x1="18.36" y1="5.64" x2="19.78" y2="4.22"/></svg>';
    }
  };

  let initialTheme = "dark";
  try {
    const saved = localStorage.getItem("omnicalc-theme");
    if (saved === "light" || saved === "dark") {
      initialTheme = saved;
    }
  } catch (_) {}
  setTheme(initialTheme);
  if (themeBtn) {
    themeBtn.addEventListener("click", () => {
      setTheme(root.getAttribute("data-theme") === "light" ? "dark" : "light");
    });
  }

  /* ---------- Copy Helpers ---------- */
  document.querySelectorAll("[data-copy-target]").forEach((btn) => {
    btn.addEventListener("click", async () => {
      const target = document.getElementById(btn.dataset.copyTarget);
      if (!target) return;
      const text = target.textContent.trim();
      try {
        await navigator.clipboard.writeText(text);
        const orig = btn.textContent;
        btn.textContent = "Copied";
        btn.classList.add("copied");
        setTimeout(() => {
          btn.textContent = orig;
          btn.classList.remove("copied");
        }, 1600);
      } catch (_) {
        const range = document.createRange();
        range.selectNodeContents(target);
        const sel = window.getSelection();
        sel.removeAllRanges();
        sel.addRange(range);
      }
    });
  });

  /* ---------- Fetch Latest GitHub Release ---------- */
  const formatBytes = (bytes) => `${(bytes / (1024 * 1024)).toFixed(2)} MB`;

  const applyRelease = (info) => {
    document.querySelectorAll("[data-release-version]").forEach((el) => {
      el.textContent = info.version;
    });
    document.querySelectorAll("[data-release-size]").forEach((el) => {
      el.textContent = formatBytes(info.sizeBytes);
    });
    document.querySelectorAll("[data-release-date]").forEach((el) => {
      el.textContent = info.date;
    });
    document.querySelectorAll("[data-download-apk]").forEach((el) => {
      el.href = info.url;
    });
    document.querySelectorAll("[data-release-page]").forEach((el) => {
      el.href = info.pageUrl;
    });
    const shaEl = document.getElementById("apk-sha256");
    if (shaEl && info.sha256) shaEl.textContent = info.sha256;
  };

  applyRelease(FALLBACK_RELEASE);

  if (document.getElementById("apk-sha256")) {
    fetch(RELEASE_API, { headers: { Accept: "application/vnd.github+json" } })
      .then((res) => (res.ok ? res.json() : null))
      .then((data) => {
        if (!data || !Array.isArray(data.assets)) return;
        const apk = data.assets.find((a) => a.name === "OmniCalc.apk");
        if (!apk) return;
        const published = data.published_at
          ? new Date(data.published_at).toLocaleDateString("en-US", {
              month: "short",
              day: "numeric",
              year: "numeric"
            })
          : FALLBACK_RELEASE.date;
        const digest = typeof apk.digest === "string" ? apk.digest.replace(/^sha256:/, "") : FALLBACK_RELEASE.sha256;
        applyRelease({
          version: data.tag_name || FALLBACK_RELEASE.version,
          sizeBytes: apk.size || FALLBACK_RELEASE.sizeBytes,
          date: published,
          url: apk.browser_download_url || FALLBACK_RELEASE.url,
          pageUrl: data.html_url || FALLBACK_RELEASE.pageUrl,
          sha256: digest
        });
      })
      .catch(() => {});
  }

  /* ---------- Digit Grouping (Matches App Default: INDIAN) ---------- */
  const groupingSelect = document.getElementById("grouping-style");
  let groupingStyle = "INDIAN";

  const groupDigits = (intStr, style) => {
    if (style === "NONE" || intStr.length <= 3) return intStr;
    if (style === "WESTERN") {
      return intStr.replace(/\B(?=(\d{3})+(?!\d))/g, ",");
    }
    if (style === "SPACE") {
      return intStr.replace(/\B(?=(\d{3})+(?!\d))/g, " ");
    }
    // INDIAN: 12,34,567
    const last3 = intStr.slice(-3);
    const rest = intStr.slice(0, -3).replace(/\B(?=(\d{2})+(?!\d))/g, ",");
    return `${rest},${last3}`;
  };

  const formatNumber = (num, style, maxFrac = 10, fixedDecimals = null) => {
    if (!Number.isFinite(num)) return "Error";
    if (Object.is(num, -0) || num === 0) {
      return fixedDecimals !== null ? `0${fixedDecimals > 0 ? "." + "0".repeat(fixedDecimals) : ""}` : "0";
    }
    const neg = num < 0;
    const abs = Math.abs(num);
    if (fixedDecimals === null && (abs >= 1e14 || abs < 1e-6)) {
      return (neg ? "-" : "") + abs.toExponential(6).replace(/\.?0+e/, "e");
    }
    let raw;
    if (fixedDecimals !== null) {
      raw = abs.toFixed(fixedDecimals);
    } else {
      raw = Number(abs.toPrecision(12)).toString();
      if (raw.includes("e")) return (neg ? "-" : "") + raw;
      if (raw.includes(".")) {
        const [i, d] = raw.split(".");
        raw = d.length > maxFrac ? abs.toFixed(maxFrac).replace(/\.?0+$/, "") : raw;
      }
    }
    const parts = raw.split(".");
    const grouped = groupDigits(parts[0], style);
    return (neg ? "-" : "") + (parts.length > 1 ? `${grouped}.${parts[1]}` : grouped);
  };

  const groupSignedBigInt = (str, style) => {
    const neg = str.startsWith("-");
    const body = neg ? str.slice(1) : str;
    return (neg ? "-" : "") + groupDigits(body, style);
  };

  /* ---------- Interactive Phone Tabs ---------- */
  const tabs = document.querySelectorAll(".phone-tab");
  const panels = document.querySelectorAll(".demo-panel");

  tabs.forEach((tab) => {
    tab.addEventListener("click", () => {
      const target = tab.dataset.tab;
      tabs.forEach((t) => t.setAttribute("aria-selected", String(t === tab)));
      panels.forEach((p) => { p.hidden = p.id !== `panel-${target}`; });
    });
  });

  /* ---------- Safe Recursive-Descent Math Parser (No eval!) ---------- */
  let angleUnit = "DEG";

  const factorial = (n) => {
    if (!Number.isFinite(n) || n < 0 || Math.floor(n) !== n || n > 170) return NaN;
    let res = 1;
    for (let i = 2; i <= n; i += 1) res *= i;
    return res;
  };

  const tokenize = (expr) => {
    const s = expr
      .replace(/×/g, "*")
      .replace(/÷/g, "/")
      .replace(/−/g, "-")
      .replace(/π/g, "pi")
      .replace(/√/g, "sqrt")
      .replace(/\s+/g, "");
    const tokens = [];
    let i = 0;
    while (i < s.length) {
      const ch = s[i];
      if (/[0-9.]/.test(ch)) {
        let num = "";
        while (i < s.length && /[0-9.]/.test(s[i])) {
          num += s[i];
          i += 1;
        }
        tokens.push({ type: "num", val: parseFloat(num) });
      } else if (/[a-zA-Z]/.test(ch)) {
        let id = "";
        while (i < s.length && /[a-zA-Z]/.test(s[i])) {
          id += s[i];
          i += 1;
        }
        const low = id.toLowerCase();
        if (low === "pi") tokens.push({ type: "num", val: Math.PI });
        else if (low === "e") tokens.push({ type: "num", val: Math.E });
        else tokens.push({ type: "fn", val: low });
      } else if ("+-*/^()%!".includes(ch)) {
        tokens.push({ type: "op", val: ch });
        i += 1;
      } else {
        throw new Error("Syntax");
      }
    }
    // Insert implicit multiplication
    const out = [];
    for (let k = 0; k < tokens.length; k += 1) {
      const cur = tokens[k];
      if (out.length > 0) {
        const prev = out[out.length - 1];
        const prevEnds = prev.type === "num" || (prev.type === "op" && (prev.val === ")" || prev.val === "!"));
        const curStarts = cur.type === "num" || cur.type === "fn" || (cur.type === "op" && cur.val === "(");
        if (prevEnds && curStarts) out.push({ type: "op", val: "*" });
      }
      out.push(cur);
    }
    return out;
  };

  const evaluateExpr = (expr) => {
    if (!expr.trim()) return 0;
    const tokens = tokenize(expr);
    let pos = 0;
    const peek = () => tokens[pos];
    const consume = () => tokens[pos++];

    const toRad = (x) => (angleUnit === "DEG" ? (x * Math.PI) / 180 : x);

    const parseAdd = () => {
      let left = parseMul();
      while (peek() && peek().type === "op" && (peek().val === "+" || peek().val === "-")) {
        const op = consume().val;
        const right = parseMul();
        left = op === "+" ? left + right : left - right;
      }
      return left;
    };

    const parseMul = () => {
      let left = parseUnary();
      while (peek() && peek().type === "op" && (peek().val === "*" || peek().val === "/" || peek().val === "%")) {
        const op = consume().val;
        const right = parseUnary();
        if (op === "*") left *= right;
        else if (op === "/") left = right === 0 ? NaN : left / right;
        else left = left % right;
      }
      return left;
    };

    const parseUnary = () => {
      if (peek() && peek().type === "op" && (peek().val === "+" || peek().val === "-")) {
        const op = consume().val;
        const v = parseUnary();
        return op === "-" ? -v : v;
      }
      return parsePow();
    };

    const parsePow = () => {
      let base = parsePostfix();
      if (peek() && peek().type === "op" && peek().val === "^") {
        consume();
        const exp = parseUnary();
        base = Math.pow(base, exp);
      }
      return base;
    };

    const parsePostfix = () => {
      let v = parsePrimary();
      while (peek() && peek().type === "op" && peek().val === "!") {
        consume();
        v = factorial(v);
      }
      return v;
    };

    const parsePrimary = () => {
      const tok = peek();
      if (!tok) throw new Error("Incomplete");
      if (tok.type === "num") {
        consume();
        return tok.val;
      }
      if (tok.type === "fn") {
        consume();
        if (!peek() || peek().val !== "(") throw new Error("Syntax");
        consume();
        const arg = parseAdd();
        if (!peek() || peek().val !== ")") throw new Error("Parens");
        consume();
        switch (tok.val) {
          case "sin": return Math.abs(Math.sin(toRad(arg))) < 1e-12 ? 0 : Math.sin(toRad(arg));
          case "cos": return Math.abs(Math.cos(toRad(arg))) < 1e-12 ? 0 : Math.cos(toRad(arg));
          case "tan": return Math.tan(toRad(arg));
          case "sqrt": return Math.sqrt(arg);
          case "ln": return Math.log(arg);
          case "log": return Math.log10(arg);
          default: throw new Error("Unknown fn");
        }
      }
      if (tok.type === "op" && tok.val === "(") {
        consume();
        const inner = parseAdd();
        if (peek() && peek().val === ")") consume();
        return inner;
      }
      throw new Error("Syntax");
    };

    const result = parseAdd();
    if (pos !== tokens.length) throw new Error("Syntax");
    return result;
  };

  /* ---------- Calculator Demo Wiring ---------- */
  const calcPrev = document.getElementById("calc-prev");
  const calcInput = document.getElementById("calc-input");
  const calcResult = document.getElementById("calc-result");
  const angleBtn = document.getElementById("angle-toggle");
  let expr = "123456+789";

  const renderCalc = () => {
    if (!calcInput || !calcResult) return;
    calcInput.textContent = expr || "0";
    try {
      const val = evaluateExpr(expr);
      calcResult.textContent = Number.isFinite(val) ? formatNumber(val, groupingStyle) : "—";
    } catch (_) {
      calcResult.textContent = "…";
    }
  };

  if (angleBtn) {
    angleBtn.addEventListener("click", () => {
      angleUnit = angleUnit === "DEG" ? "RAD" : "DEG";
      angleBtn.textContent = angleUnit;
      renderCalc();
    });
  }

  document.querySelectorAll("[data-calc-key]").forEach((btn) => {
    btn.addEventListener("click", () => {
      const k = btn.dataset.calcKey;
      if (k === "AC") {
        expr = "";
      } else if (k === "DEL") {
        expr = expr.slice(0, -1);
      } else if (k === "=") {
        try {
          const val = evaluateExpr(expr);
          if (Number.isFinite(val)) {
            if (calcPrev) calcPrev.textContent = `${expr} =`;
            expr = String(Number(val.toPrecision(12)));
          }
        } catch (_) {
          if (calcResult) calcResult.textContent = "Error";
          return;
        }
      } else if (k === "sin" || k === "cos" || k === "sqrt" || k === "ln") {
        expr += `${k}(`;
      } else {
        expr += k;
      }
      renderCalc();
    });
  });

  if (calcPrev) {
    calcPrev.addEventListener("click", () => {
      const prev = calcPrev.textContent.replace(/\s*=\s*$/, "").trim();
      if (prev) {
        expr = prev;
        renderCalc();
      }
    });
  }

  /* ---------- Currency Demo (Exact Offline Snapshot from CurrencyEngine.kt) ---------- */
  const FX_RATES = {
    USD: { rate: 1, decimals: 2, symbol: "$" },
    INR: { rate: 92.954692, decimals: 2, symbol: "₹" },
    EUR: { rate: 0.934272, decimals: 2, symbol: "€" },
    GBP: { rate: 0.782334, decimals: 2, symbol: "£" },
    JPY: { rate: 161.934861, decimals: 0, symbol: "¥" },
    AED: { rate: 3.6725, decimals: 2, symbol: "د.إ" },
    SGD: { rate: 1.299118, decimals: 2, symbol: "S$" },
    AUD: { rate: 1.534458, decimals: 2, symbol: "A$" },
    CAD: { rate: 1.434995, decimals: 2, symbol: "C$" },
    CHF: { rate: 0.863205, decimals: 2, symbol: "Fr" },
    KWD: { rate: 0.311477, decimals: 3, symbol: "KD" }
  };

  const fxAmount = document.getElementById("fx-amount");
  const fxFrom = document.getElementById("fx-from");
  const fxTo = document.getElementById("fx-to");
  const fxOutput = document.getElementById("fx-output");
  const fxForward = document.getElementById("fx-forward");
  const fxReverse = document.getElementById("fx-reverse");
  const fxSwap = document.getElementById("fx-swap");
  const fxChips = document.getElementById("fx-chips");

  const renderFxChips = () => {
    if (!fxChips) return;
    const items = groupingStyle === "INDIAN"
      ? [["100", "100"], ["1000", "1K"], ["10000", "10K"], ["100000", "1L"]]
      : [["100", "100"], ["1000", "1K"], ["10000", "10K"], ["100000", "100K"]];
    fxChips.innerHTML = "";
    items.forEach(([val, lbl]) => {
      const b = document.createElement("button");
      b.type = "button";
      b.className = "mini-pill";
      b.textContent = lbl;
      b.addEventListener("click", () => {
        if (fxAmount) fxAmount.value = val;
        renderFx();
      });
      fxChips.appendChild(b);
    });
  };

  const renderFx = () => {
    if (!fxAmount || !fxFrom || !fxTo || !fxOutput) return;
    const from = FX_RATES[fxFrom.value];
    const to = FX_RATES[fxTo.value];
    const amt = parseFloat(fxAmount.value.replace(/,/g, ""));
    if (!Number.isFinite(amt)) {
      fxOutput.textContent = "—";
      return;
    }
    const unitRate = to.rate / from.rate;
    const converted = amt * unitRate;
    fxOutput.textContent = `${to.symbol} ${formatNumber(converted, groupingStyle, to.decimals, to.decimals)}`;
    if (fxForward) {
      fxForward.textContent = `1 ${fxFrom.value} = ${to.symbol}${formatNumber(unitRate, groupingStyle, 4, 4)} ${fxTo.value}`;
    }
    if (fxReverse) {
      fxReverse.textContent = `1 ${fxTo.value} = ${from.symbol}${formatNumber(1 / unitRate, groupingStyle, 4, 4)} ${fxFrom.value}`;
    }
  };

  if (fxAmount) fxAmount.addEventListener("input", renderFx);
  if (fxFrom) fxFrom.addEventListener("change", renderFx);
  if (fxTo) fxTo.addEventListener("change", renderFx);
  if (fxSwap) {
    let deg = 0;
    fxSwap.addEventListener("click", () => {
      const tmp = fxFrom.value;
      fxFrom.value = fxTo.value;
      fxTo.value = tmp;
      deg += 180;
      fxSwap.style.transform = `rotate(${deg}deg)`;
      renderFx();
    });
  }

  /* ---------- Programmer Demo (64-bit BigInt) ---------- */
  let progVal = 1234567n;
  let progBase = 10;
  const progInput = document.getElementById("prog-input");
  const progRows = document.querySelectorAll("[data-prog-base]");
  const progPop = document.getElementById("prog-pop");
  const progBits = document.getElementById("prog-bits");

  const chunkGroup = (str, size) => {
    const rev = str.split("").reverse().join("");
    const groups = rev.match(new RegExp(`.{1,${size}}`, "g")) || [str];
    return groups.join(" ").split("").reverse().join("");
  };

  const renderProg = (syncInput = false) => {
    const mask = (1n << 64n) - 1n;
    const unsigned = progVal & mask;
    const hexEl = document.getElementById("prog-hex");
    const decEl = document.getElementById("prog-dec");
    const octEl = document.getElementById("prog-oct");
    const binEl = document.getElementById("prog-bin");
    if (hexEl) hexEl.textContent = chunkGroup(unsigned.toString(16).toUpperCase(), 4);
    if (decEl) decEl.textContent = groupSignedBigInt(progVal.toString(10), groupingStyle);
    if (octEl) octEl.textContent = chunkGroup(unsigned.toString(8), 3);
    const binRaw = unsigned.toString(2);
    const binPad = binRaw.padStart(Math.max(8, Math.ceil(binRaw.length / 4) * 4), "0");
    if (binEl) binEl.textContent = chunkGroup(binPad, 4);

    if (progPop) {
      const ones = binRaw.split("").filter((c) => c === "1").length;
      progPop.textContent = `POP: ${ones}`;
    }
    if (progBits) {
      progBits.textContent = `BITS: ${unsigned === 0n ? 0 : binRaw.length}`;
    }
    if (syncInput && progInput) {
      progInput.value = progBase === 10 ? progVal.toString(10) : unsigned.toString(progBase).toUpperCase();
    }
  };

  progRows.forEach((row) => {
    row.addEventListener("click", () => {
      progBase = Number(row.dataset.progBase);
      progRows.forEach((r) => r.setAttribute("aria-pressed", String(r === row)));
      renderProg(true);
    });
  });

  if (progInput) {
    progInput.addEventListener("input", () => {
      const clean = progInput.value.replace(/[\s,]/g, "");
      if (!clean || clean === "-") {
        progVal = 0n;
        renderProg(false);
        return;
      }
      try {
        if (progBase === 10) progVal = BigInt(clean);
        else if (progBase === 16) progVal = BigInt(`0x${clean}`);
        else if (progBase === 8) progVal = BigInt(`0o${clean}`);
        else if (progBase === 2) progVal = BigInt(`0b${clean}`);
        renderProg(false);
      } catch (_) {}
    });
  }

  document.querySelectorAll("[data-prog-op]").forEach((btn) => {
    btn.addEventListener("click", () => {
      const op = btn.dataset.progOp;
      const mask = (1n << 64n) - 1n;
      if (op === "SHL") progVal = (progVal << 1n) & mask;
      else if (op === "SHR") progVal = progVal >> 1n;
      else if (op === "INC") progVal += 1n;
      else if (op === "XOR") progVal ^= 0xffn;
      else if (op === "NOT") progVal = (~progVal) & 0xffffffffn;
      else if (op === "AC") progVal = 0n;
      renderProg(true);
    });
  });

  if (groupingSelect) {
    groupingSelect.addEventListener("change", () => {
      groupingStyle = groupingSelect.value;
      renderCalc();
      renderFxChips();
      renderFx();
      renderProg(false);
    });
  }

  renderCalc();
  renderFxChips();
  renderFx();
  renderProg(true);

  /* ---------- Gentle Scroll Reveal ---------- */
  if ("IntersectionObserver" in window) {
    document.documentElement.classList.add("js-ready");
    const obs = new IntersectionObserver(
      (entries) => {
        entries.forEach((e) => {
          if (e.isIntersecting) {
            e.target.classList.add("in-view");
            obs.unobserve(e.target);
          }
        });
      },
      { threshold: 0.1 }
    );
    document.querySelectorAll(".reveal").forEach((el) => obs.observe(el));
  }
})();
