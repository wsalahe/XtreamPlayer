# Visual direction (v2)

Generated with the Gemini image model, then implemented in Compose. No generated picture is
ever used as a screen: the mocks below are the reference, the app is code.

Palette: base #050507 with a deep violet-blue ambient glow; glass surfaces at 6-10% white over
the base; hairline edges at 10% white; one saturated accent per section (violet, blue, teal, gold).
Type: one display size per screen, one section size, one body size, nothing below 12sp.
Spacing: 8-point rhythm (4/8/12/16/24/32). Radii: 24 cards, 16 inner surfaces, 12 chips.
Signature: the accent glow behind the active tile and the raised home button.

## Files
- `art/mock-home.png` - home direction
- `art/mock-live.png` - live grid direction
- `art/mock-detail.png` - movie detail sheet direction
- `art/icon-mark.png` - app icon mark (violet-blue play mark, teal rim light)
- `art/splash-mark.png` - splash mark
- `art/xtream-styleboard.png` - first style board pass

## Prompts
Home: "modern mobile app screen mockup, Arabic RTL, premium streaming player, deep near-black
background with violet-to-blue radial glow, glassy cards with 24px radius and top-edge highlights,
bold large Arabic greeting, glass server card with teal status dot, large featured hero with
gradient scrim and one violet play button, horizontal row of wide continue-watching cards peeking
the next at the edge, two-column grid of four category tiles with line icons, big counts and one
saturated accent each, floating glass nav bar with raised circular home button."

Live: "live TV channel browser, Arabic RTL, deep near-black with teal ambient glow, bold title with
item count, glass search field and channel-number button, pill category rail with a saturated
teal-to-blue active chip and edge peek, dense two-column grid of dark glass channel cards with
centred logos, number badges, hearts and bold names, floating glass nav with raised home button."

Detail: "movie detail sheet, Arabic RTL, one large rounded glass sheet over a dimmed backdrop,
cinematic backdrop with gradient scrim, large bold Arabic title, glass metadata pills, wide
violet-to-blue gradient play button plus a secondary glass button, section heading and plot,
horizontal cast portraits peeking at the edge, season chips with a gradient active chip."

Icon: "premium app icon, near-black with violet-to-blue radial glow, abstract play mark of two
overlapping rounded shapes with teal rim light and bloom, no text, crisp vector, gentle depth."
