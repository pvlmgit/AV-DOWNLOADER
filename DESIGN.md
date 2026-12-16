# One UI 9.5 — Complete Design System MD (PVLM AV DOWNLOADER)

**Single source of truth** for PVLM AV DOWNLOADER (`com.pvlm.av.downloader`) — One UI 9.5 tokens, Android Jetpack Compose theme & components, motion, accessibility, and parity matrix.

---

## 1. Token File — DTCG JSON

Canonical token file saved at `tokens/oneui-9.5.tokens.json`.

### Color Tokens
| Token | Light | Dark | Notes |
|---|---|---|---|
| `color.bg.primary` | `#FFFFFF` | `#000000` | True black in dark mode |
| `color.bg.surface` | `#F5F5F5` | `#1C1C1C` | Group cards & containers |
| `color.bg.glass` | `rgba(255,255,255,0.72)` | `rgba(28,28,28,0.72)` | Floating tab bar & glass |
| `color.bg.pressed` | `#E8E8E8` | `#2A2A2A` | Pressed / secondary surface |
| `color.text.primary` | `#1C1B1F` | `#E6E1E5` | Primary text |
| `color.text.secondary` | `#49454F` | `#CAC4D0` | Secondary labels & icons |
| `color.accent.primary` | `#1976D2` | `#42A5F5` | Primary accent |
| `color.accent.soft` | `#E3F0FD` | `#1A2C3D` | Active pill / tint |
| `color.divider` | `rgba(0,0,0,0.06)` | `rgba(255,255,255,0.08)` | 54dp inset list dividers |
| `color.control.switch-off` | `#E0E0E0` | `#3A3A3A` | Switch track off |
| `color.glass.border` | `rgba(255,255,255,0.5)` | `rgba(255,255,255,0.12)` | 1dp glass border |
| `color.semantic.error` | `#BA1A1A` | `#FFB4AB` | Error state |
| `color.semantic.success` | `#2E7D32` | `#A5D6A7` | Completed / success |
| `color.semantic.warning` | `#B26A00` | `#FFB77C` | Warning state |

### Radii & Spacing
- **Radii:** `sm = 8dp`, `md = 12dp`, `lg = 18dp` (cards), `xl = 24dp`, `full = 999dp` (pills)
- **Spacing:** `xs = 4dp`, `sm = 8dp`, `md = 14dp`, `lg = 16dp`, `xl = 20dp`, `xxl = 22dp`

### Typography (SamsungOne / System Sans + `sp`)
- **Display:** `32sp`, Bold (700), `-0.5sp` tracking, `38sp` line height
- **Title Large:** `22sp`, SemiBold (600)
- **Title Medium:** `15sp`, Medium (500)
- **Body:** `15sp`, Regular (400)
- **Caption:** `13sp`, Regular (400)
- **Group Title:** `13sp`, SemiBold (600)
- **Tab Label:** `10sp`, SemiBold (600), `+0.2sp` tracking

---

## 2. Components (`OneUIComponents.kt`)

| Component | Radius | Height | Key Detail |
|---|---|---|---|
| `OneUIGroupTitle` | — | — | `13sp/600`, `start=8dp, bottom=8dp`, secondary color |
| `OneUIGroupCard` | `18dp` | auto | `--bg-surface`, zero inner padding, clips rows |
| `OneUIRow` | — | `≥48dp` | `14dp` v / `16dp` h, `24dp` icon, `54dp` inset divider (hidden on last) |
| `OneUISwitch` | `999dp` | `32dp` (`52dp` w) | `28dp` white thumb, `20dp` travel, `220ms` Basic easing |
| `OneUIFloatingTabBar` | `999dp` | `64dp` | `glassBackground` + `1dp glassBorder`, `accentSoft` active pill |
| `QuickDownloadActivity` | `28dp` top | sheet | `QUICK DOWNLOAD` uppercase header, One UI 9.5 cards & pills |

---

## 3. Motion Specification
- **One UI Basic Curve:** `CubicBezierEasing(0.22f, 0.25f, 0.00f, 1.00f)`
- **Durations:** `150ms` fast (row press), `220ms` medium (switch, tab pill), `300ms` slow (theme swap, card enter). Floor `100ms`, ceiling `500ms`.

---

## 4. Accessibility Checklist
- Body contrast `≥4.5:1`, large text & icons `≥3:1` in both themes.
- Interactive touch targets `≥48×48dp`.
- `Role.Switch` on switches, `contentDescription` on icon-only buttons.
- `sp` text sizing throughout; true black `#000000` in dark mode.
- Color-independent state indicators (pill + color on tabs, position + color on switches).

---

## 5. Porting Rule
> **Port the tokens 1:1. Delegate the material to the platform.**
