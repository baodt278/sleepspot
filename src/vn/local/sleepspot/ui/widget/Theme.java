package vn.local.sleepspot.ui.widget;

import android.content.Context;
import vn.local.sleepspot.R;
import vn.local.sleepspot.core.Lang;
import vn.local.sleepspot.data.*;

/** Colour schemes. Order is what the picker shows; the id is what gets saved. */
public final class Theme {
    public final String id, name, en;
    public final int style, bg, card, accent, onAccent, text, dim;
    public final int[] sleep, wake, ring;       // card gradients for the two modes, ring screen gradient
    public final boolean light;

    private Theme(String id, String name, String en, int style, boolean light, int bg, int card, int accent, int onAccent,
                  int text, int dim, int[] sleep, int[] wake, int[] ring) {
        this.id = id; this.name = name; this.en = en; this.style = style; this.light = light; this.bg = bg; this.card = card;
        this.accent = accent; this.onAccent = onAccent; this.text = text; this.dim = dim;
        this.sleep = sleep; this.wake = wake; this.ring = ring;
    }
    private static int[] c(int... x) { return x; }

    public static final Theme[] ALL = {
        new Theme("night", "Đêm xanh", "Blue night", R.style.Night, false, 0xFF0B1026, 0xFF1A2145, 0xFFF6C453, 0xFF0B1026, 0xFFF2F4FF, 0xFF9AA3CC,
                c(0xFF3B4FD8, 0xFF2A2F8F), c(0xFFB0306F, 0xFF5B2A86), c(0xFF2A2F6F, 0xFF6B3A78, 0xFFD9825B)),
        new Theme("dawn", "Bình minh", "Dawn", R.style.Dawn, false, 0xFF24121F, 0xFF3D2033, 0xFFFFB37A, 0xFF24121F, 0xFFFFF1EA, 0xFFCFA3AE,
                c(0xFFC2504F, 0xFF7E2F62), c(0xFFB5622D, 0xFF8A3148), c(0xFF4A2352, 0xFFB5485D, 0xFFE59A5F)),
        new Theme("ocean", "Đại dương", "Ocean", R.style.Ocean, false, 0xFF061A24, 0xFF0E2E3D, 0xFF5FE0D0, 0xFF061A24, 0xFFE9FBFF, 0xFF8DB8C6,
                c(0xFF0B7A99, 0xFF0B4570), c(0xFF157A6E, 0xFF0C4A5E), c(0xFF062B45, 0xFF0B6485, 0xFF3BA79C)),
        new Theme("forest", "Rừng thông", "Pine forest", R.style.Forest, false, 0xFF0C1A14, 0xFF183026, 0xFFC9E265, 0xFF0C1A14, 0xFFF0FAF2, 0xFF97B8A5,
                c(0xFF2A7A4E, 0xFF164A3A), c(0xFF6B7526, 0xFF34501F), c(0xFF0F2E2A, 0xFF2C6B4B, 0xFF9AA04A)),
        new Theme("violet", "Tím mộng mơ", "Dreamy violet", R.style.Violet, false, 0xFF170D2B, 0xFF2A1A4A, 0xFFFF9EDB, 0xFF170D2B, 0xFFF8F0FF, 0xFFB5A0D6,
                c(0xFF7A3FE0, 0xFF45239C), c(0xFFB83A9B, 0xFF5E2399), c(0xFF2B1660, 0xFF7B35A8, 0xFFE0709F)),
        new Theme("coffee", "Cà phê", "Coffee", R.style.Coffee, false, 0xFF1B1310, 0xFF30231D, 0xFFE8B98A, 0xFF1B1310, 0xFFFBF1E8, 0xFFBDA392,
                c(0xFF85573A, 0xFF52321F), c(0xFF9A4A3A, 0xFF592C28), c(0xFF2E1F1A, 0xFF7A4B34, 0xFFD09A66)),
        new Theme("neon", "Neon", "Neon", R.style.Neon, false, 0xFF0A0A14, 0xFF191A2E, 0xFF2CF5C4, 0xFF0A0A14, 0xFFF3F5FF, 0xFF9698BD,
                c(0xFF5B2BFF, 0xFFC0189A), c(0xFFD0215E, 0xFF6A1FD0), c(0xFF14104A, 0xFF7A1FC0, 0xFFE0307F)),
        new Theme("black", "Đen tuyền (OLED)", "Pure black (OLED)", R.style.Black, false, 0xFF000000, 0xFF151515, 0xFFFFFFFF, 0xFF000000, 0xFFF5F5F5, 0xFF9A9A9A,
                c(0xFF2B2B2B, 0xFF1C1C1C), c(0xFF343030, 0xFF1E1A1A), c(0xFF000000, 0xFF0E0E0E, 0xFF262626)),
        new Theme("sunset", "Hoàng hôn", "Sunset", R.style.Sunset, false, 0xFF1D1026, 0xFF33203F, 0xFFFF8A5C, 0xFF1D1026, 0xFFFFF0EA, 0xFFC2A0BE,
                c(0xFFE0563F, 0xFF9A2F6B), c(0xFF8A3FA8, 0xFF4E2A80), c(0xFF3A1C5A, 0xFFB8416A, 0xFFF0935A)),
        new Theme("wine", "Rượu vang", "Red wine", R.style.Wine, false, 0xFF1C0A10, 0xFF35141F, 0xFFE9A6A6, 0xFF1C0A10, 0xFFFFF0F1, 0xFFC49AA3,
                c(0xFF9C2740, 0xFF5A1530), c(0xFF7A2A5C, 0xFF451638), c(0xFF2A0C18, 0xFF7A1F38, 0xFFC46A5A)),
        new Theme("gold", "Hoàng gia", "Royal gold", R.style.Gold, false, 0xFF12110B, 0xFF25231A, 0xFFE6C35C, 0xFF12110B, 0xFFFBF6E4, 0xFFB5AC8C,
                c(0xFF7A6420, 0xFF463A14), c(0xFF6B4A22, 0xFF3D2A16), c(0xFF1A180E, 0xFF5A4A1C, 0xFFB8963E)),
        new Theme("ice", "Băng giá", "Ice", R.style.Ice, false, 0xFF0D1822, 0xFF1A2B3A, 0xFFA8DCFF, 0xFF0D1822, 0xFFF0F8FF, 0xFF98B0C4,
                c(0xFF3E7399, 0xFF274C70), c(0xFF56689E, 0xFF34406E), c(0xFF14263A, 0xFF3C6A92, 0xFF8FC0DC)),
        new Theme("aurora", "Cực quang", "Aurora", R.style.Aurora, false, 0xFF08151C, 0xFF122932, 0xFF7CF2A8, 0xFF08151C, 0xFFECFFF6, 0xFF8FB8B4,
                c(0xFF14806A, 0xFF3A4AA0), c(0xFF6A3FA8, 0xFF2A5C9C), c(0xFF0A1E34, 0xFF1C6E6A, 0xFF8A5AC0)),
        new Theme("candy", "Kẹo hồng", "Pink candy", R.style.Candy, false, 0xFF22101E, 0xFF3B1F35, 0xFFFF8FC4, 0xFF22101E, 0xFFFFF0F8, 0xFFCFA0BD,
                c(0xFFD23F8A, 0xFF8A3AA0), c(0xFF6A56D0, 0xFF9A3FA8), c(0xFF3A1A44, 0xFFB8408A, 0xFFF59AB0)),
        new Theme("slate", "Xám chì", "Slate", R.style.Slate, false, 0xFF15181D, 0xFF23282F, 0xFF8FB4FF, 0xFF15181D, 0xFFF0F3F8, 0xFF9CA6B5,
                c(0xFF465467, 0xFF2E3846), c(0xFF5A4F6E, 0xFF383046), c(0xFF1C2128, 0xFF3E4A5C, 0xFF7A8AA0)),
        new Theme("sakura", "Hoa anh đào", "Cherry blossom", R.style.Sakura, true, 0xFFFFF3F6, 0xFFFFFFFF, 0xFFC2386B, 0xFFFFFFFF, 0xFF3C1C2A, 0xFF8A6473,
                c(0xFFCF4F80, 0xFFA83A78), c(0xFF9A4FC0, 0xFF6E3AA0), c(0xFF9C4A8A, 0xFFCF5B84, 0xFFE59A8A)),
        new Theme("sky", "Trời sáng", "Clear sky", R.style.Sky, true, 0xFFF1F6FF, 0xFFFFFFFF, 0xFF1F5FD0, 0xFFFFFFFF, 0xFF14233F, 0xFF5B6C8C,
                c(0xFF2F74E0, 0xFF2450B0), c(0xFF0E8078, 0xFF0B5F78), c(0xFF2A56A8, 0xFF3F86CF, 0xFFE0A060)),
        new Theme("mint", "Bạc hà", "Mint", R.style.Mint, true, 0xFFEFFAF5, 0xFFFFFFFF, 0xFF0F7A5A, 0xFFFFFFFF, 0xFF12302A, 0xFF567A70,
                c(0xFF178062, 0xFF0E5F63), c(0xFF3F6FB0, 0xFF2C4F8C), c(0xFF12605A, 0xFF2F9478, 0xFFC0B060)),
        new Theme("cream", "Kem sữa", "Cream", R.style.Cream, true, 0xFFFBF5EA, 0xFFFFFFFF, 0xFF9A5A1C, 0xFFFFFFFF, 0xFF3A2A1A, 0xFF85705A,
                c(0xFFA8642A, 0xFF7C4524), c(0xFFA04A4A, 0xFF6E3440), c(0xFF6E4428, 0xFFB0703A, 0xFFE0AC6A)),
        new Theme("lavender", "Oải hương", "Lavender", R.style.Lavender, true, 0xFFF6F2FF, 0xFFFFFFFF, 0xFF6A46C0, 0xFFFFFFFF, 0xFF2A1E48, 0xFF74689A,
                c(0xFF7A56CC, 0xFF5438A0), c(0xFFB04A8C, 0xFF7A3480), c(0xFF4A369A, 0xFF8A62C4, 0xFFDC94A8)),
    };

    public String name() { return Lang.tr(name, en); }

    public static Theme of(Context c) {
        String id = Prefs.THEME.get(c);
        for (Theme t : ALL) if (t.id.equals(id)) return t;
        return ALL[0];
    }
}
