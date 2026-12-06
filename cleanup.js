// Rule-based cleanup for dictated text. Free, offline, no AI needed.
// Same rules as the Windows app (cleanup.py).
(function (root) {
  const FILLERS = /\b(?:um+|uh+|uhm+|erm+|er|ah+|hmm+|mm+|mhm)\b[,.]?\s*/gi;

  const SPOKEN = [
    [/\s*\bnew paragraph\b\s*/gi, '\n\n'],
    [/\s*\bnew line\b\s*/gi, '\n'],
    [/\s*\b(?:full stop|period)\b/gi, '.'],
    [/\s*\bcomma\b/gi, ','],
    [/\s*\bquestion mark\b/gi, '?'],
    [/\s*\bexclamation (?:mark|point)\b/gi, '!'],
    [/\s*\bcolon\b/gi, ':'],
  ];

  function applyDictionary(text, dict) {
    if (!dict) return text;
    for (const [from, to] of Object.entries(dict)) {
      if (!from.trim()) continue;
      const esc = from.trim().replace(/[.*+?^${}()|[\]\\]/g, '\\$&');
      text = text.replace(new RegExp('\\b' + esc + '\\b', 'gi'), to);
    }
    return text;
  }

  function cleanup(text, opts) {
    opts = opts || {};
    let t = ' ' + (text || '') + ' ';
    // "scratch that" deletes the sentence/clause just spoken before it
    while (/\bscratch that\b/i.test(t)) {
      t = t.replace(/(^|[.!?\n])[^.!?\n]*?\bscratch that\b[.,!?]?/i, '$1');
    }
    t = t.replace(FILLERS, '');
    if (opts.spokenPunctuation !== false) for (const [re, rep] of SPOKEN) t = t.replace(re, rep);
    t = t.replace(/\b(\w+)(\s+\1\b)+/gi, '$1');          // "the the" -> "the"
    t = applyDictionary(t, opts.dictionary);
    t = t.replace(/[ \t]+/g, ' ')
         .replace(/ +([,.!?:;])/g, '$1')
         .replace(/([,.!?:;])(?=[A-Za-z])/g, '$1 ')
         .replace(/,([.!?])/g, '$1')
         .replace(/ *\n */g, '\n')
         .trim();
    t = t.replace(/\bi\b(?=[\s',.!?]|$)/g, 'I');
    t = t.replace(/(^|[.!?]\s+|\n)([a-z])/g, (m, p, c) => p + c.toUpperCase());
    if (t && /[A-Za-z0-9)]$/.test(t) && t.split(/\s+/).length >= 3) t += '.';
    return t;
  }

  root.WhisprCleanup = { cleanup, applyDictionary };
  if (typeof module !== 'undefined') module.exports = root.WhisprCleanup;
})(typeof window !== 'undefined' ? window : globalThis);
