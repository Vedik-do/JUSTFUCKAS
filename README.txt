This version is NOT a skeleton. It does two real things:

1) Cancels Mowzie's boss themes (so you won't hear Mowzie music anymore).
2) Plays your custom boss tracks when the boss is nearby (client-side).

Boss detection uses entity IDs:
- mowziesmobs:frostmaw
- mowziesmobs:ferrous_wroughtnaut
- mowziesmobs:umvuthi

Custom tracks must exist in a resource pack under:
assets/mowziestrackscompat/sounds/
and be mapped in assets/mowziestrackscompat/sounds.json

Build via GitHub Actions, then install the built jar from the Actions artifact.
