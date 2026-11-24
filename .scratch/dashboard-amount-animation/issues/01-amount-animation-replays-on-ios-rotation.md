# Dashboard amount animation replays on every iOS screen rotation

Status: done

## What happens

On iOS, each screen rotation replays the dashboard amount-change animation, even when the values have not changed.

## Expected

The animation runs only when an amount actually changes, e.g. after a new transaction or the day-change refresh (see 05ff73bfe, 3d7633387). Rotation alone should not trigger it.

## Steps to reproduce

1. Open the dashboard on iOS.
2. Wait for the amounts to settle.
3. Rotate the device. The amount animation plays again.
4. Rotate again. It plays again each time.

## Notes

- This probably came with the recent dashboard refresh work (resume and day-change recalculation). Check whether rotation triggers the resume or recalc path on iOS, or whether the animation's "previous value" state is lost when the composable is recomposed or recreated (`remember` vs `rememberSaveable`/ViewModel).
- Check that Android configuration changes don't do the same.
- Start with a failing test that reproduces it (TDD).

## Comments

- Fixed: rotation swaps PortraitCards/LandscapeCards, which reset the positional rememberSaveable. The "already animated" map is now hoisted into CardsContent (rememberAnimatedTargets) and keyed per amount. Test: AnimateBigDecimalUITest.
