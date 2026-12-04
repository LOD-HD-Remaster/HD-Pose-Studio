# HD Pose Studio: choosing your view and being guided (Phase 9.1) {#experience-modes}

This page covers only what Phase 9.1 added. Everything else is in the earlier manuals, which stay the reference: [Phase 8.1G manual](../hd-pose-studio-manual-8-1g/USER_MANUAL.md) (start-up, window tour, battle clips, baselines, export) and [Phase 9 manual](../hd-pose-studio-manual-9/USER_MANUAL_PHASE9.md) (several keys at once, saving). The headings carry the help topic ids the editor uses (`{#id}`), so an interactive manual can link to them.

## Getting started {#getting-started}
Click a body part in the list or in the 3D view, rotate it with the sliders or the coloured rings, press Ctrl+Z if you do not like it. Your work is autosaved; Ctrl+S saves the project. If you are not sure where to start, open **What do you want to fix?**.

## Your view: Beginner, Intermediate, Advanced {#experience-modes}
The **View** box at the left of the top bar decides how much you see. It never changes your pose, animation, corrections, undo history or settings, and it is remembered on this computer (not inside your projects).

| View | Meant for | You see |
| --- | --- | --- |
| Beginner | first-time users | body-part list, Rotate joints, Move hands and feet, weapon, playing an animation, Add correction, Original / Corrected, Undo / Redo / Reset, Save |
| Intermediate | making animation corrections | adds the skeleton list, full hand/foot controls, weapon grips, the **Keys** menu (select several keys, copy, move, duplicate, adjust a joint across keys, import a pose), correction scope, and the original-skeleton overlay. Playback range, zoom, blend and fade settings are under **More timeline options** |
| Advanced | experts | everything, with technical names (FK/IK, baseline, bake, provenance, timing, attachment modes) |

Controls that cannot work for your character are hidden outside Advanced: no weapon means no Weapon tab; the animation-clip tab appears only for battle characters. A control you cannot see still keeps its setting.

## Plain words and their technical names {#technical}
Rotate joints = FK. Move hands and feet = IK. Move entire character = Root translation only. Adjust joint across keyframes = Nudge joint rotation. Show original skeleton = Baseline ghost. Save grip adjustments to keyframes = Bake grips. Add correction = Insert key. Original = Baseline only. Corrected + fade = Blended. Advanced shows the technical names; tooltips give both.

## What do you want to fix? {#scopes}
Pick a job; the editor selects the right tools, shows the scope it will use and lists the steps. It saves nothing by itself.
- **Correct body posture**: rotate joints; a key saves only the joints you move.
- **Reposition a hand or foot**: drag the hand or foot; the elbow or knee follows.
- **Correct weapon placement**: move and turn the weapon; a key saves only the weapon.
- **Correct weapon grip**: set where each hand holds the weapon; a key saves body and weapon.
- **Move the whole character**: shift the entire character; a key moves nothing else.
- **Correct an animation segment**: shows the timeline range and key tools.
Greyed entries tell you why they are not available (for example no weapon). Under the timeline, the line **What a key will change** always states the effect of the current scope.

## Playing and correcting {#timeline}
Space plays. Move to a frame, change the pose, press **Add correction** (K). **Back to original here** removes your correction at that frame; **Delete correction** removes selected corrections; both can be undone. Compare with **Original** and **Corrected**.

## Several keyframes {#keyframes}
See the Phase 9 manual: click, Ctrl+click and Shift+click to select; the Keys menu; one undo step each; nothing is overwritten.

## Other topics {#rotate-joints}
`rotate-joints`, `hands-feet`, `weapon`, `move-character`, `blend`, `grips`, `saving`, `compare` are short built-in explanations available from **Help > Help topics** and with **F1** for where you are working.

## Help and the manual {#saving}
**Help > Open the full user manual** opens the manual file. The editor looks for it, in order, at: the Java property `posestudio.manual`, the environment variable `HD_POSE_STUDIO_MANUAL`, `manual_path` in `%USERPROFILE%\.hd-pose-studio\experience.json`, then the workspace `docs` manual folders above the save folder. If none is found it says so and the built-in topics still work. No installation location is assumed. Set a path by adding `"manual_path": "C:\\path\\to\\manual.md"` to that file (the editor keeps it when it saves your view).

## Saving, and giving your work to the game {#saving}
Three different things, three different names:
- **Save Pose**: one pose file of what you see now. Useful for importing the pose into an animation later.
- **Save Project** (Ctrl+S): your animation and all your corrections together, so you can continue tomorrow. The first time it asks for a name; it never replaces a file without asking. **Save As** (Ctrl+Shift+S) makes a copy under a new name.
- **Export for the Game**: the file the game reads to replay your corrections. It asks where to save and never replaces a file without asking.
You can do the whole job in Beginner: Load Animation, pick a body part and rotate it (or Move hands and feet), Add correction, compare Original and Corrected, Save Project, Export for the Game.

## The guide panel
When you pick a job under **What do you want to fix?**, its description, steps and the "what a key will change" line appear at the top of the right-hand panel. Close it with **Close guide**; nothing is changed by closing.

## What the game can replay {#technical}
Some tools are hidden, greyed out or refuse a key when the game cannot replay them, and the panel says why. Examples: a character holding a bow has joint corrections only (no bow position, no whole-character moves); Dart's older battle body is not replayed yet; battle animations never use the floor lock. Field animations and static poses have no such limits. Advanced mode keeps every tool.

## Names
Animations show the name stored with the animation (for example **Harpoon**). The file name, slot and hashes are in Advanced mode's details.
