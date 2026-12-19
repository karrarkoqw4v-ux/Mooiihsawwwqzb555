using System.Collections.Generic;
using System.Text;

// Minimal Arabic shaper for UGUI (which renders left-to-right without contextual forms).
// Converts letters to Presentation Forms-B, applies Lam-Alef ligatures, then reverses each line
// while keeping digits / Latin runs in reading order.
public static class Arabic
{
    // isolated, final, initial, medial (0 = form doesn't exist)
    static readonly Dictionary<char, int[]> Forms = new Dictionary<char, int[]>
    {
        {'\u0621', new[]{0xFE80,0,0,0}},
        {'\u0622', new[]{0xFE81,0xFE82,0,0}},
        {'\u0623', new[]{0xFE83,0xFE84,0,0}},
        {'\u0624', new[]{0xFE85,0xFE86,0,0}},
        {'\u0625', new[]{0xFE87,0xFE88,0,0}},
        {'\u0626', new[]{0xFE89,0xFE8A,0xFE8B,0xFE8C}},
        {'\u0627', new[]{0xFE8D,0xFE8E,0,0}},
        {'\u0628', new[]{0xFE8F,0xFE90,0xFE91,0xFE92}},
        {'\u0629', new[]{0xFE93,0xFE94,0,0}},
        {'\u062A', new[]{0xFE95,0xFE96,0xFE97,0xFE98}},
        {'\u062B', new[]{0xFE99,0xFE9A,0xFE9B,0xFE9C}},
        {'\u062C', new[]{0xFE9D,0xFE9E,0xFE9F,0xFEA0}},
        {'\u062D', new[]{0xFEA1,0xFEA2,0xFEA3,0xFEA4}},
        {'\u062E', new[]{0xFEA5,0xFEA6,0xFEA7,0xFEA8}},
        {'\u062F', new[]{0xFEA9,0xFEAA,0,0}},
        {'\u0630', new[]{0xFEAB,0xFEAC,0,0}},
        {'\u0631', new[]{0xFEAD,0xFEAE,0,0}},
        {'\u0632', new[]{0xFEAF,0xFEB0,0,0}},
        {'\u0633', new[]{0xFEB1,0xFEB2,0xFEB3,0xFEB4}},
        {'\u0634', new[]{0xFEB5,0xFEB6,0xFEB7,0xFEB8}},
        {'\u0635', new[]{0xFEB9,0xFEBA,0xFEBB,0xFEBC}},
        {'\u0636', new[]{0xFEBD,0xFEBE,0xFEBF,0xFEC0}},
        {'\u0637', new[]{0xFEC1,0xFEC2,0xFEC3,0xFEC4}},
        {'\u0638', new[]{0xFEC5,0xFEC6,0xFEC7,0xFEC8}},
        {'\u0639', new[]{0xFEC9,0xFECA,0xFECB,0xFECC}},
        {'\u063A', new[]{0xFECD,0xFECE,0xFECF,0xFED0}},
        {'\u0641', new[]{0xFED1,0xFED2,0xFED3,0xFED4}},
        {'\u0642', new[]{0xFED5,0xFED6,0xFED7,0xFED8}},
        {'\u0643', new[]{0xFED9,0xFEDA,0xFEDB,0xFEDC}},
        {'\u0644', new[]{0xFEDD,0xFEDE,0xFEDF,0xFEE0}},
        {'\u0645', new[]{0xFEE1,0xFEE2,0xFEE3,0xFEE4}},
        {'\u0646', new[]{0xFEE5,0xFEE6,0xFEE7,0xFEE8}},
        {'\u0647', new[]{0xFEE9,0xFEEA,0xFEEB,0xFEEC}},
        {'\u0648', new[]{0xFEED,0xFEEE,0,0}},
        {'\u0649', new[]{0xFEEF,0xFEF0,0,0}},
        {'\u064A', new[]{0xFEF1,0xFEF2,0xFEF3,0xFEF4}},
        {'\u067E', new[]{0xFB56,0xFB57,0xFB58,0xFB59}},
        {'\u0686', new[]{0xFB7A,0xFB7B,0xFB7C,0xFB7D}},
        {'\u06AF', new[]{0xFB92,0xFB93,0xFB94,0xFB95}},
        {'\u06A9', new[]{0xFB8E,0xFB8F,0xFB90,0xFB91}},
        {'\u06CC', new[]{0xFBFC,0xFBFD,0xFBFE,0xFBFF}},
    };

    static bool IsHaraka(char c) => c >= '\u064B' && c <= '\u0652';
    static bool ConnectsNext(char c) => Forms.TryGetValue(c, out var f) && f[2] != 0;
    static bool Known(char c) => Forms.ContainsKey(c);

    static readonly Dictionary<string, string> Cache = new Dictionary<string, string>();

    public static string Fix(string s)
    {
        if (string.IsNullOrEmpty(s)) return s;
        if (Cache.TryGetValue(s, out var r)) return r;
        var lines = s.Split('\n');
        for (int i = 0; i < lines.Length; i++) lines[i] = Line(lines[i]);
        r = string.Join("\n", lines);
        if (Cache.Count > 4000) Cache.Clear();
        Cache[s] = r;
        return r;
    }

    static bool HasArabic(string s)
    {
        foreach (char c in s) if (c >= '\u0600' && c <= '\u06FF') return true;
        return false;
    }

    static string Line(string s)
    {
        if (!HasArabic(s)) return s;
        // strip harakat for reliable joining
        var src = new StringBuilder();
        foreach (char c in s) if (!IsHaraka(c)) src.Append(c);
        string t = src.ToString();
        var shaped = new StringBuilder();
        for (int i = 0; i < t.Length; i++)
        {
            char c = t[i];
            if (!Known(c)) { shaped.Append(c); continue; }
            char prev = i > 0 ? t[i - 1] : ' ';
            char next = i + 1 < t.Length ? t[i + 1] : ' ';
            bool joinPrev = ConnectsNext(prev);
            // Lam-Alef ligatures
            if (c == '\u0644' && (next == '\u0627' || next == '\u0623' || next == '\u0625' || next == '\u0622'))
            {
                int baseIso = next == '\u0622' ? 0xFEF5 : next == '\u0623' ? 0xFEF7 : next == '\u0625' ? 0xFEF9 : 0xFEFB;
                shaped.Append((char)(joinPrev ? baseIso + 1 : baseIso));
                i++;
                continue;
            }
            bool joinNext = Known(next) && ConnectsNext(c);
            var f = Forms[c];
            int form;
            if (joinPrev && joinNext && f[3] != 0) form = f[3];
            else if (joinPrev && f[1] != 0) form = f[1];
            else if (joinNext && f[2] != 0) form = f[2];
            else form = f[0];
            shaped.Append((char)form);
        }
        // Reverse for LTR renderer, keeping LTR runs (digits/latin) intact
        string sh = shaped.ToString();
        var outp = new StringBuilder(sh.Length);
        int k = sh.Length - 1;
        while (k >= 0)
        {
            if (IsLtr(sh[k]))
            {
                int end = k;
                while (k >= 0 && (IsLtr(sh[k]) || (sh[k] == ' ' && k > 0 && IsLtr(sh[k - 1]) ) || sh[k] == '.' || sh[k] == ':' || sh[k] == '%' || sh[k] == ',')) k--;
                // trim leading spaces kept inside run
                int start = k + 1;
                while (start < end && sh[start] == ' ') start++;
                for (int q = k + 1; q < start; q++) outp.Append(' ');
                outp.Append(sh, start, end - start + 1);
            }
            else
            {
                char c = sh[k];
                outp.Append(Mirror(c));
                k--;
            }
        }
        return outp.ToString();
    }

    static bool IsLtr(char c) => (c >= '0' && c <= '9') || (c >= 'A' && c <= 'Z') || (c >= 'a' && c <= 'z') || (c >= '\u0660' && c <= '\u0669') || c == '$';

    static char Mirror(char c)
    {
        switch (c)
        {
            case '(': return ')';
            case ')': return '(';
            case '[': return ']';
            case ']': return '[';
            case '<': return '>';
            case '>': return '<';
            case '«': return '»';
            case '»': return '«';
            default: return c;
        }
    }
}
