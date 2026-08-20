# Third-Party Notices

This project includes material from the following third parties. Their notices are retained here as their licenses require.

## CleanroomMC ForgeDevEnv

The build system, Gradle scripts, and development environment configuration in this repository originate from the ForgeDevEnv template.

- Source: https://github.com/CleanroomMC/ForgeDevEnv
- Revision used: `8f63f346dde23de759b01398917a19719efd2f43`
- License: MIT

```text
MIT License

Copyright (c) 2022 CleanroomMC

Permission is hereby granted, free of charge, to any person obtaining a copy
of this software and associated documentation files (the "Software"), to deal
in the Software without restriction, including without limitation the rights
to use, copy, modify, merge, publish, distribute, sublicense, and/or sell
copies of the Software, and to permit persons to whom the Software is
furnished to do so, subject to the following conditions:

The above copyright notice and this permission notice shall be included in all
copies or substantial portions of the Software.

THE SOFTWARE IS PROVIDED "AS IS", WITHOUT WARRANTY OF ANY KIND, EXPRESS OR
IMPLIED, INCLUDING BUT NOT LIMITED TO THE WARRANTIES OF MERCHANTABILITY,
FITNESS FOR A PARTICULAR PURPOSE AND NONINFRINGEMENT. IN NO EVENT SHALL THE
AUTHORS OR COPYRIGHT HOLDERS BE LIABLE FOR ANY CLAIM, DAMAGES OR OTHER
LIABILITY, WHETHER IN AN ACTION OF CONTRACT, TORT OR OTHERWISE, ARISING FROM,
OUT OF OR IN CONNECTION WITH THE SOFTWARE OR THE USE OR OTHER DEALINGS IN THE
SOFTWARE.
```

## Inventory Tweaks API

Three annotation and enum types from the Inventory Tweaks API are carried in this repository under
`src/main/java/invtweaks/api/container/`, so that this mod can offer sort buttons to Inventory
Tweaks without ever requiring it. The annotations are read reflectively when Inventory Tweaks is
installed and do nothing at all when it is not. No other class here refers to an Inventory Tweaks
type, and no dependency on it is declared in the shipping metadata.

- Source: https://github.com/Kobata/inventory-tweaks
- Version the shape was taken from: 1.64
- Authors: Jimeo Wan and Kobata, per the mod's own metadata
- License: MIT, from that repository's `LICENSE.md`

```text
Inventory Tweaks Mod License (MIT)

"Copyright (c) 2011-2013 Marwane Kalam-Alami

Permission is hereby granted, free of charge, to any person obtaining a copy
of this software and associated documentation files (the "Software"), to deal
in the Software without restriction, including without limitation the rights
to use, copy, modify, merge, publish, distribute, sublicense, and/or sell
copies of the Software, and to permit persons to whom the Software is
furnished to do so, subject to the following conditions:

The above copyright notice and this permission notice shall be included in
all copies or substantial portions of the Software.

THE SOFTWARE IS PROVIDED "AS IS", WITHOUT WARRANTY OF ANY KIND, EXPRESS OR
IMPLIED, INCLUDING BUT NOT LIMITED TO THE WARRANTIES OF MERCHANTABILITY,
FITNESS FOR A PARTICULAR PURPOSE AND NONINFRINGEMENT. IN NO EVENT SHALL THE
AUTHORS OR COPYRIGHT HOLDERS BE LIABLE FOR ANY CLAIM, DAMAGES OR OTHER
LIABILITY, WHETHER IN AN ACTION OF CONTRACT, TORT OR OTHERWISE, ARISING FROM,
OUT OF OR IN CONNECTION WITH THE SOFTWARE OR THE USE OR OTHER DEALINGS IN
THE SOFTWARE."
```
