# Material 3 Expressive Compass & Level — Figma Design Spec

- **Figma File**: [Material 3 Expressive Compass & Level](https://www.figma.com/design/JkAE2kercm22Skfa5hso09/Material-3-Expressive-Compass---Level)
- **Active Page**: `Interactive Prototype`

## 1. Color Tokens (OnePlus Vermilion Dark)
- **Surface**: `#0E0E11`
- **Surface Container Low**: `#18181B`
- **Surface Container High**: `#222228`
- **Surface Container Highest**: `#2E2E36`
- **On Surface**: `#F4F4F6`
- **On Surface Variant**: `#A1A1AA`
- **Primary / Accent**: `#D9381E`
- **On Primary**: `#FFFFFF`
- **Success**: `#22C55E`
- **Outline Variant**: `#3F3F46`

## 2. Iconography Consistency Rules
All icons across **all 4 screens** must use the **same** `Simple Design System` icon set, **same size (`18px` or `20px`)**, and **same stroke weight** so there is zero visual mismatch when Smart Animating:
- **Top-Right Left Button (`Theme Studio Button`)**: `Settings` (gear) — `#F4F4F6`
- **Top-Right Right Button (`Calibration Button`)**: `Sliders` — `#F4F4F6`
- **Top-Left Chip (`True North Chip`)**: `Navigation` / `ArrowUp` — `#D9381E`
- **Bottom Nav `Compass` (`Tab Compass`)**: `Compass` — `#FFFFFF` when active, `#A1A1AA` when inactive
- **Bottom Nav `Level` (`Tab Level`)**: `Ruler` / `Maximize` / `Activity` — `#FFFFFF` when active, `#A1A1AA` when inactive

## 3. Prototype Transitions
- **Same-shell navigation** (`Compass` ↔ `Bearing Locked`, `Compass` ↔ `Level`, `2D Bullseye` ↔ `1D Edge`):
  - `On tap` → `Navigate to` → `Smart animate`, `Ease in and out`, `320ms`
- **Bottom Sheet Overlays** (`Theme Studio Sheet`, `Calibration & Haptics`):
  - `On tap` → `Open overlay`, `Bottom center`, `Close when clicking outside`, `Add background behind overlay`
  - Animation: `Move in` from `Bottom`, `Ease out`, `320ms`
  - Close / Finish buttons: `On tap` → `Close overlay`

## 4. Expanded 4-Tab Navigation (`Compass | Level | Map | Track`)
- **Bottom `Instrument Pill Nav`**: 4 tabs (`Compass`, `Level`, `Map`, `Track`) in `#2E2E36` pill container (`radius: 999`, `1px` `#3F3F46`). Active tab uses `#D9381E` fill + `#FFFFFF` text/icon; inactive tabs use `#A1A1AA`.

## 5. Screen 7 — Map View (GPS / OpenStreetMap Fallback)
- **Top Bar**: `N / S / E / W` orientation pill on left; `Settings` (left) + `Sliders` (right) on right.
- **Map Canvas**: Demo OpenStreetMap-style dark map with current GPS pin & accuracy ring.
- **Map Action Controls**: `Locate` (recenter), `Download` (save current map view), `Delete` (clear cached map).

## 6. Screen 8 — GPS Tracking & Backtrack
- **Top Bar**: `Backtracking ON` status chip on left; `Settings` + `Sliders` on right.
- **Path Canvas**: Breadcrumb GPS trail showing recorded path & backtrack route.
- **Telemetry**: Distance, Duration, Elevation gain.
- **Track Controls**: `Start` / `Pause` / `Resume` / `Delete` pill buttons.

---

# Material 3 Expressive Compass & Level — Complete Theme Tokens (72 Stitch Screens)
6 Built-in Palettes × 3 Surface Modes (**Dark**, **Light**, **AMOLED**) = **18 Theme Combinations**

### Core & AMOLED Surfaces
| Token | Hex |
| :--- | :--- |
| `vermilion-accent` | `#D9381E` |
| `success` | `#22C55E` |
| `warning` | `#F59E0B` |
| `amoled-surface` | `#000000` |
| `amoled-container-low` | `#0A0A0C` |
| `amoled-container-high` | `#141417` |
| `amoled-container-highest` | `#1E1E22` |

### OnePlus Vermilion (Light)
| Token | Hex |
| :--- | :--- |
| `light-primary` | `#B51D04` |
| `light-on-primary` | `#FFFFFF` |
| `light-primary-container` | `#D9381E` |
| `light-on-primary-container` | `#FFFCFF` |
| `light-secondary` | `#9F402E` |
| `light-on-secondary` | `#FFFFFF` |
| `light-secondary-container` | `#FD8771` |
| `light-on-secondary-container` | `#732012` |
| `light-tertiary` | `#8D4B00` |
| `light-on-tertiary` | `#FFFFFF` |
| `light-tertiary-container` | `#B26000` |
| `light-on-tertiary-container` | `#FFFCFF` |
| `light-error` | `#BA1A1A` |
| `light-on-error` | `#FFFFFF` |
| `light-error-container` | `#FFDAD6` |
| `light-on-error-container` | `#93000A` |
| `light-background` | `#FDF8FD` |
| `light-on-background` | `#1C1B1F` |
| `light-surface` | `#FDF8FD` |
| `light-surface-dim` | `#DDD9DE` |
| `light-surface-bright` | `#FDF8FD` |
| `light-surface-container-lowest` | `#FFFFFF` |
| `light-surface-container-low` | `#F7F2F8` |
| `light-surface-container` | `#F1ECF2` |
| `light-surface-container-high` | `#EBE7EC` |
| `light-surface-container-highest` | `#E5E1E7` |
| `light-on-surface` | `#1C1B1F` |
| `light-surface-variant` | `#FFDAD3` |
| `light-on-surface-variant` | `#5B403B` |
| `light-outline` | `#907069` |
| `light-outline-variant` | `#E4BEB6` |
| `light-inverse-surface` | `#313034` |
| `light-inverse-on-surface` | `#F4EFF5` |
| `light-inverse-primary` | `#FFB4A6` |

### OnePlus Vermilion (Dark)
| Token | Hex |
| :--- | :--- |
| `dark-primary` | `#FFB4A6` |
| `dark-on-primary` | `#660900` |
| `dark-primary-container` | `#D9381E` |
| `dark-on-primary-container` | `#FFFCFF` |
| `dark-secondary` | `#FFB4A6` |
| `dark-on-secondary` | `#611206` |
| `dark-secondary-container` | `#80291A` |
| `dark-on-secondary-container` | `#FF9A87` |
| `dark-tertiary` | `#FFB77D` |
| `dark-on-tertiary` | `#4D2600` |
| `dark-tertiary-container` | `#B26000` |
| `dark-on-tertiary-container` | `#FFFCFF` |
| `dark-error` | `#FFB4AB` |
| `dark-on-error` | `#690005` |
| `dark-error-container` | `#93000A` |
| `dark-on-error-container` | `#FFDAD6` |
| `dark-background` | `#141317` |
| `dark-on-background` | `#E5E1E7` |
| `dark-surface` | `#141317` |
| `dark-surface-dim` | `#141317` |
| `dark-surface-bright` | `#3A383D` |
| `dark-surface-container-lowest` | `#0E0E11` |
| `dark-surface-container-low` | `#1C1B1F` |
| `dark-surface-container` | `#201F23` |
| `dark-surface-container-high` | `#2B292D` |
| `dark-surface-container-highest` | `#353438` |
| `dark-on-surface` | `#E5E1E7` |
| `dark-surface-variant` | `#5B403B` |
| `dark-on-surface-variant` | `#E4BEB6` |
| `dark-outline` | `#AB8982` |
| `dark-outline-variant` | `#5B403B` |
| `dark-inverse-surface` | `#E5E1E7` |
| `dark-inverse-on-surface` | `#313034` |
| `dark-inverse-primary` | `#B82007` |

### Expressive Botanical (Dark)
| Token | Hex |
| :--- | :--- |
| `botanical-surface` | `#0F1511` |
| `botanical-surface-container-low` | `#171E19` |
| `botanical-surface-container-high` | `#232C25` |
| `botanical-surface-container-highest` | `#2D372F` |
| `botanical-on-surface` | `#E0E6E0` |
| `botanical-on-surface-variant` | `#B9C7BB` |
| `botanical-primary` | `#8CE668` |
| `botanical-on-primary` | `#0B2900` |
| `botanical-primary-container` | `#266D36` |
| `botanical-on-primary-container` | `#E4FFE0` |
| `botanical-tertiary` | `#A3E635` |

### Expressive Botanical (Light)
| Token | Hex |
| :--- | :--- |
| `botanical-light-surface` | `#F5FAF6` |
| `botanical-light-surface-container-low` | `#ECF4ED` |
| `botanical-light-surface-container-high` | `#E0ECE2` |
| `botanical-light-surface-container-highest` | `#D5E4D8` |
| `botanical-light-on-surface` | `#121C14` |
| `botanical-light-on-surface-variant` | `#3D4F41` |
| `botanical-light-primary` | `#1D6B31` |
| `botanical-light-on-primary` | `#FFFFFF` |
| `botanical-light-primary-container` | `#266D36` |
| `botanical-light-on-primary-container` | `#FFFFFF` |

### Cobalt Telemetry (Dark)
| Token | Hex |
| :--- | :--- |
| `cobalt-surface` | `#0F141A` |
| `cobalt-surface-container-low` | `#161C24` |
| `cobalt-surface-container-high` | `#212934` |
| `cobalt-surface-container-highest` | `#2B3543` |
| `cobalt-on-surface` | `#E1E7EF` |
| `cobalt-on-surface-variant` | `#B6C3D4` |
| `cobalt-primary` | `#67E8F9` |
| `cobalt-on-primary` | `#002A33` |
| `cobalt-primary-container` | `#1D4ED8` |
| `cobalt-on-primary-container` | `#EFF6FF` |
| `cobalt-tertiary` | `#38BDF8` |

### Cobalt Telemetry (Light)
| Token | Hex |
| :--- | :--- |
| `cobalt-light-surface` | `#F5F8FC` |
| `cobalt-light-surface-container-low` | `#ECF2F9` |
| `cobalt-light-surface-container-high` | `#E0E9F4` |
| `cobalt-light-surface-container-highest` | `#D5E1EF` |
| `cobalt-light-on-surface` | `#101824` |
| `cobalt-light-on-surface-variant` | `#3D4C61` |
| `cobalt-light-primary` | `#1D4ED8` |
| `cobalt-light-on-primary` | `#FFFFFF` |
| `cobalt-light-primary-container` | `#1D4ED8` |
| `cobalt-light-on-primary-container` | `#FFFFFF` |

### Solar Terracotta (Dark)
| Token | Hex |
| :--- | :--- |
| `terracotta-surface` | `#171210` |
| `terracotta-surface-container-low` | `#201A17` |
| `terracotta-surface-container-high` | `#2C231F` |
| `terracotta-surface-container-highest` | `#372D28` |
| `terracotta-on-surface` | `#EDE0DA` |
| `terracotta-on-surface-variant` | `#D6BEB4` |
| `terracotta-primary` | `#FDBA74` |
| `terracotta-on-primary` | `#3D1A00` |
| `terracotta-primary-container` | `#C2410C` |
| `terracotta-on-primary-container` | `#FFF7ED` |
| `terracotta-tertiary` | `#FBBF24` |

### Solar Terracotta (Light)
| Token | Hex |
| :--- | :--- |
| `terracotta-light-surface` | `#FCF7F4` |
| `terracotta-light-surface-container-low` | `#F7EFEA` |
| `terracotta-light-surface-container-high` | `#EFE3DC` |
| `terracotta-light-surface-container-highest` | `#E7D8CF` |
| `terracotta-light-on-surface` | `#211510` |
| `terracotta-light-on-surface-variant` | `#594338` |
| `terracotta-light-primary` | `#B83B0A` |
| `terracotta-light-on-primary` | `#FFFFFF` |
| `terracotta-light-primary-container` | `#C2410C` |
| `terracotta-light-on-primary-container` | `#FFFFFF` |

### Ultraviolet Pulse (Dark)
| Token | Hex |
| :--- | :--- |
| `ultraviolet-surface` | `#14111B` |
| `ultraviolet-surface-container-low` | `#1C1826` |
| `ultraviolet-surface-container-high` | `#272235` |
| `ultraviolet-surface-container-highest` | `#322C42` |
| `ultraviolet-on-surface` | `#E8E1F5` |
| `ultraviolet-on-surface-variant` | `#C9BBE0` |
| `ultraviolet-primary` | `#F472B6` |
| `ultraviolet-on-primary` | `#3B0726` |
| `ultraviolet-primary-container` | `#6D28D9` |
| `ultraviolet-on-primary-container` | `#F5F3FF` |
| `ultraviolet-tertiary` | `#C084FC` |

### Ultraviolet Pulse (Light)
| Token | Hex |
| :--- | :--- |
| `ultraviolet-light-surface` | `#F9F6FD` |
| `ultraviolet-light-surface-container-low` | `#F1ECF9` |
| `ultraviolet-light-surface-container-high` | `#E7DFF4` |
| `ultraviolet-light-surface-container-highest` | `#DDD2EF` |
| `ultraviolet-light-on-surface` | `#1B1426` |
| `ultraviolet-light-on-surface-variant` | `#4D3F66` |
| `ultraviolet-light-primary` | `#6D28D9` |
| `ultraviolet-light-on-primary` | `#FFFFFF` |
| `ultraviolet-light-primary-container` | `#6D28D9` |
| `ultraviolet-light-on-primary-container` | `#FFFFFF` |

### Monochrome Precision / Swiss Titanium (Dark)
| Token | Hex |
| :--- | :--- |
| `swiss-surface` | `#111113` |
| `swiss-surface-container-low` | `#19191C` |
| `swiss-surface-container-high` | `#252529` |
| `swiss-surface-container-highest` | `#303036` |
| `swiss-on-surface` | `#F4F4F5` |
| `swiss-on-surface-variant` | `#C4C4CC` |
| `swiss-primary` | `#FFFFFF` |
| `swiss-on-primary` | `#111113` |
| `swiss-primary-container` | `#3F3F46` |
| `swiss-on-primary-container` | `#FFFFFF` |
| `swiss-tertiary` | `#D4D4D8` |

### Monochrome Precision / Swiss Titanium (Light)
| Token | Hex |
| :--- | :--- |
| `swiss-light-surface` | `#F8F8FA` |
| `swiss-light-surface-container-low` | `#F0F0F4` |
| `swiss-light-surface-container-high` | `#E5E5EA` |
| `swiss-light-surface-container-highest` | `#DADAE0` |
| `swiss-light-on-surface` | `#111113` |
| `swiss-light-on-surface-variant` | `#484852` |
| `swiss-light-primary` | `#18181B` |
| `swiss-light-on-primary` | `#FFFFFF` |
| `swiss-light-primary-container` | `#27272A` |
| `swiss-light-on-primary-container` | `#FFFFFF` |

### Other Tokens
| Token | Hex |
| :--- | :--- |
| `sm` | `8px` |
| `DEFAULT` | `12px` |
| `md` | `16px` |
| `lg` | `20px` |
| `xl` | `24px` |
| `2xl` | `28px` |
| `full` | `9999px` |
| `gutter-xs` | `4px` |
| `gutter-sm` | `8px` |
| `gutter-md` | `12px` |
| `gutter-lg` | `16px` |
| `gutter-xl` | `24px` |
| `section` | `32px` |
| `page-margin` | `16px` |
