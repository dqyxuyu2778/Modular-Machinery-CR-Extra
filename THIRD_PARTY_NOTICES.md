# Modular Machinery CR Extra — licensing and credits

Original contributions to Modular Machinery CR Extra are licensed under
the GNU General Public License, version 3 only (SPDX `GPL-3.0-only`).
See [LICENSE](LICENSE). Third-party works retain their own terms.

## References and third-party components

- **MMCE-Complement** — Copyright (c) 2022 CleanroomMC. The batch timing and
  structure attachment rules reference [revision 647d629490e60fe6457f21c0f575ef5af98dc395](https://github.com/Greediest-Studio/MMCE-Complement/tree/647d629490e60fe6457f21c0f575ef5af98dc395).
  The [MIT notice](docs/licenses/MMCE-Complement-LICENSE.txt) accompanies
  the repository and both JARs.
- **Gradle Wrapper** — the wrapper scripts and bootstrap JAR in the repository
  retain their Apache-2.0 notices. The wrapper JAR includes the license at
  `META-INF/LICENSE`. These build tools are not bundled in the mod.
- **Applied Energistics 2** — the ME port layout in
  `assets/ae2/screens/eotp_core/me_port.json` uses the [AE2 interface layout](https://github.com/AppliedEnergistics/Applied-Energistics-2/blob/1.21.1/src/main/resources/assets/ae2/screens/interface.json)
  as a reference. It adapts the slot and label positions for Extra and omits
  the toolbox and AE2 interface controls. AE2 is credited to AlgorithmX2 and
  contributors. See [AE2's licensing information](https://github.com/AppliedEnergistics/Applied-Energistics-2/tree/1.21.1#license).
  The background texture and shared widgets are provided by AE2 at runtime.

## External mods

MMCR and the optional integrations are separate dependencies. Their JARs
and the textures that Extra references at runtime remain with those mods.
The project license covers Extra's own implementations and original assets.
