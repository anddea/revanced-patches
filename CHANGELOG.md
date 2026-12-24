# [5.0.0](https://github.com/anddea/revanced-patches/compare/v4.3.0...v5.0.0) (2026-12-24)


### Bug Fixes

* **YouTube - Copy text:** Failed on older versions ([237b02e](https://github.com/anddea/revanced-patches/commit/237b02e94d2e8c1e80e79b81d3f4a04c951f1ad9))
* **YouTube - Hide player buttons:** Hiding fullscreen overlay button in the video player left an empty gap ([36732b2](https://github.com/anddea/revanced-patches/commit/36732b27a2eb7c63c311bb85dcd64c36f252b3b5))
* **YouTube - Hook download actions:** Open the offline library connections with the shared helper ([#1976](https://github.com/anddea/revanced-patches/issues/1976)) ([1a6c869](https://github.com/anddea/revanced-patches/commit/1a6c869634cc5fc5246006f649921e0dee26daee))
* **YouTube - Hook download actions:** Use YouTube-style icons and check marks in the offline library and player ([#1889](https://github.com/anddea/revanced-patches/issues/1889)) ([a29768f](https://github.com/anddea/revanced-patches/commit/a29768f1cc8b268e4d7977f5829befc77fddc056))
* **YouTube - Restore original titles:** Replace titles of the videos of playlists that can be edited ([#1988](https://github.com/anddea/revanced-patches/issues/1988)) ([06033e4](https://github.com/anddea/revanced-patches/commit/06033e4519205bfeccf0197882ecb04b1d84d0ee))
* **YouTube - Voice over translation:** Prevent translated audio from starting while video is paused ([#1832](https://github.com/anddea/revanced-patches/issues/1832)) ([7522fe2](https://github.com/anddea/revanced-patches/commit/7522fe2dbb20474b210048a97940ebf123a04e4a))
* **YouTube - Voice over translation:** Unblock finished livestreams and resume video when translation is unavailable ([#1860](https://github.com/anddea/revanced-patches/issues/1860)) ([9b2b192](https://github.com/anddea/revanced-patches/commit/9b2b19296a963c1eea346c8cb63519c7833bbace)), closes [#1806](https://github.com/anddea/revanced-patches/issues/1806)
* **YouTube - Voice-over translation:** Keep completed audio stopped ([#1868](https://github.com/anddea/revanced-patches/issues/1868)) ([ed2641a](https://github.com/anddea/revanced-patches/commit/ed2641a6ab83444a207ee1d3da1a21aae6896268))
* **YouTube - Voice-over translation:** Recover failed audio and gate stale seeks ([#1955](https://github.com/anddea/revanced-patches/issues/1955)) ([0e429b8](https://github.com/anddea/revanced-patches/commit/0e429b849be7b479150f663c34742ada863c021d))
* **YouTube & YouTube Music:** Do not stall requests on a network that drops IPv6 traffic ([#1957](https://github.com/anddea/revanced-patches/issues/1957)) ([d061ba5](https://github.com/anddea/revanced-patches/commit/d061ba534ca95dde8720c83a3d91242f62769e52))
* **YouTube & YouTube Music:** Multiple bug fixes ([3f87d1a](https://github.com/anddea/revanced-patches/commit/3f87d1af34d64fc305579122d33dbace9e1cd6bb))
* **YouTube & YT Music - GmsCore support:** Fix notification registration for patched app ([87b1fec](https://github.com/anddea/revanced-patches/commit/87b1fecfaecf67bd1578f91fd9dc4bb503357085))
* **YouTube Music - Third-party lyrics:** Normalize LRCLIB title and artist metadata ([#1888](https://github.com/anddea/revanced-patches/issues/1888)) ([6862b24](https://github.com/anddea/revanced-patches/commit/6862b24554ff3fc2196aa893c2d7c4c751741304))
* **YouTube Music:** Last played music state lost after app termination ([8595c10](https://github.com/anddea/revanced-patches/commit/8595c105ad851157ec6325ad44fdbb47b1d26e7b))
* **YouTube Music:** Tap and hold to redirect to song version did not work ([a685af8](https://github.com/anddea/revanced-patches/commit/a685af8a5d0baaa25e8562503580b57783b0d229))
* **YouTube:** Avoid class initialization deadlock between Settings and ExtendedUtils ([#1949](https://github.com/anddea/revanced-patches/issues/1949)) ([60372f9](https://github.com/anddea/revanced-patches/commit/60372f9ba26f55e77921c64afc157559cb73dae4))
* **YouTube:** Fix overlay buttons and partially applied settings on YouTube v21.39 ([#1854](https://github.com/anddea/revanced-patches/issues/1854)) ([e669864](https://github.com/anddea/revanced-patches/commit/e66986468fdaf5684d7b983e4b873dd1ed8017ae))


### Code Refactoring

* Migrate to Reseam patcher ([9d2d129](https://github.com/anddea/revanced-patches/commit/9d2d12975c02201dd4bec8e7f5f9b6f8115ae99e))


### Features

* Add a separate `WebView sign-in` patch ([6a7f83c](https://github.com/anddea/revanced-patches/commit/6a7f83cd990cf65e4f2bae489351c7f2f7d9cbbe))
* Add experimental support for `YouTube v21.39.525` and `YouTube Music v9.40.51` ([#1849](https://github.com/anddea/revanced-patches/issues/1849)) ([774dc60](https://github.com/anddea/revanced-patches/commit/774dc60f4ef2459bcdd2046d88115da9078b9fb0))
* Improvements to settings ([24c1665](https://github.com/anddea/revanced-patches/commit/24c1665ae94abd2452bcddc6f5382b64c9241019))
* Improvements to theme settings ([d23864d](https://github.com/anddea/revanced-patches/commit/d23864d416d9f587b10361a195850495223715f7))
* Multiple improvements ([#2030](https://github.com/anddea/revanced-patches/issues/2030)) by @COOLak ([446dcdd](https://github.com/anddea/revanced-patches/commit/446dcdd600d10b51c3a8598ff8ed4f5b1ebea3c0))
* **YouTube  Music:** Add `Apple Music animated artwork` patch ([cb7dc2c](https://github.com/anddea/revanced-patches/commit/cb7dc2c77cf3db688252d5d0eb7a708bdb8e4ab8))
* **YouTube - Ambient mode:** Add `Enhanced Ambient mode` setting ([b9fd055](https://github.com/anddea/revanced-patches/commit/b9fd0558abe3dd48d212662322d6d5dd252e6de6))
* **YouTube - Copy text:** Add option to select text of descriptions and posts ([9ecb6b9](https://github.com/anddea/revanced-patches/commit/9ecb6b970b71d14b2f9e4737d7a7d8ce091fc602))
* **YouTube - Gemini:** Add `Model cascade` and `Ground with Google Search` settings ([a6b946a](https://github.com/anddea/revanced-patches/commit/a6b946a85a710dae050b1b225fe1dc1664b5e6b1))
* **YouTube - Gemini:** Add spoken word highlighting to video subtitles ([#1857](https://github.com/anddea/revanced-patches/issues/1857)) ([21cb5f8](https://github.com/anddea/revanced-patches/commit/21cb5f830cc3ff2484d072040ba7f663190df497))
* **YouTube - Hide action buttons:** Add `Video action bar layout` setting ([0cea098](https://github.com/anddea/revanced-patches/commit/0cea098e251ea90c065ab645e7365e100f42f53d))
* **YouTube - Hide comments components:** Add `Comments carousel filter type` setting ([b1c4ef5](https://github.com/anddea/revanced-patches/commit/b1c4ef5e63facacafc4e7f4465b07f525ea58041))
* **YouTube - Hide feed components:** Add `Hide live streams` setting ([ebb1941](https://github.com/anddea/revanced-patches/commit/ebb1941d8907482f4e105674155f125edde611ea))
* **YouTube - Navigation bar components:** Add "Navigation bar style" setting ([221112a](https://github.com/anddea/revanced-patches/commit/221112a2cb5c4754ac5f3930118eb91bcabd009c))
* **YouTube - Navigation bar components:** Add `Enable glass navigation bar` setting ([6189145](https://github.com/anddea/revanced-patches/commit/618914539aecc6276fbe79d370315fee5a88bf18))
* **YouTube - Navigation bar components:** Add `Hide status bar` setting ([49a8ad1](https://github.com/anddea/revanced-patches/commit/49a8ad1eb19221d54181d7549dc4cf2bb3a1feb2))
* **YouTube - Navigation bar components:** Add `Swipe to switch navigation tabs` setting ([8a8fd7e](https://github.com/anddea/revanced-patches/commit/8a8fd7ef57b07582f2dba6310a8a466119f368c9))
* **YouTube - Navigation bar components:** Add `Watch later` option for `Navigation bar items` setting ([b1151a0](https://github.com/anddea/revanced-patches/commit/b1151a0616f669d294df5cc2bbfc3daf73653a09))
* **YouTube - Seekbar components:** Add `Custom seekbar thumb` setting ([a4cffc2](https://github.com/anddea/revanced-patches/commit/a4cffc2411d965566a1bcfb7d7f884e9bf0f6cf1))
* **YouTube - Seekbar components:** Add double tap gesture to show remaining time with timestamp info enabled ([18810e4](https://github.com/anddea/revanced-patches/commit/18810e45372236f97311bbfccd0597fc5b315528))
* **YouTube - Shorts components:** Add `Hide Lens button` setting ([86d8d6f](https://github.com/anddea/revanced-patches/commit/86d8d6fe12da677f248405c37e2f1d8a7421b99e))
* **YouTube - SponsorBlock:** Add support for Shorts ([fcd5a77](https://github.com/anddea/revanced-patches/commit/fcd5a775d65b287ddae4a63468ca6af2f6f309fa))
* **YouTube - Swipe controls:** Add `Volume boost` setting ([6778382](https://github.com/anddea/revanced-patches/commit/6778382a0796996b035b0c77fb457450ff6872e2))
* **YouTube - Toolbar components:** Add `Hide Messages button` setting ([0930770](https://github.com/anddea/revanced-patches/commit/09307706c043e7d327b399089c6054898ee0f1b4))
* **YouTube - Voice over translation:** Allow canceling pending translation on second VOT button tap ([#1863](https://github.com/anddea/revanced-patches/issues/1863)) ([c00e98c](https://github.com/anddea/revanced-patches/commit/c00e98cf3799efca12ba883b9082cc21ba413842))
* **YouTube & YouTube Music - Downloads:** Add `Native downloads` setting ([8413dd9](https://github.com/anddea/revanced-patches/commit/8413dd988d58455ddf6bb431e7c91d8c9dd3e4f4))
* **YouTube & YouTube Music - GmsCore support:** Allow to sign in with Google Services, without GmsCore ([ef1f35b](https://github.com/anddea/revanced-patches/commit/ef1f35ba90a4adb3e6e3e8f6b47f3fe294ed400c))
* **YouTube & YouTube Music - Miniplayer:** Add `Glass miniplayer` setting ([3490171](https://github.com/anddea/revanced-patches/commit/34901711e6cfd5ce99441c0be4f555fa75b8785c))
* **YouTube & YouTube Music - Player components:** Add casting settings ([5264d64](https://github.com/anddea/revanced-patches/commit/5264d64500e93d2c6196dc20ad8ef5aec071ecf7))
* **YouTube & YouTube Music - Theme:** Add `Settings card shading` setting ([feeb1e0](https://github.com/anddea/revanced-patches/commit/feeb1e0934fe6095dc51fcb754fbb9f8f46cc22f))
* **YouTube & YouTube Music:** Add `Glass menus` patch ([83b6395](https://github.com/anddea/revanced-patches/commit/83b6395f872e59e7d75532a13ff4a7d3f7aa6950))
* **YouTube & YouTube Music:** Add `Google WebView` option to `Sign in with` setting alongisde with `GmsCore` and `Reseam Keyring` options ([64f80f5](https://github.com/anddea/revanced-patches/commit/64f80f58d7f99a94703d20c8682cd1aad12c6437))
* **YouTube & YouTube Music:** Add `Use app theme color` setting for RVX settings ([c809e0c](https://github.com/anddea/revanced-patches/commit/c809e0cde93398b80c35c199a1b8d7672d639535))
* **YouTube & YT Music:** Add `Skip silence` patch ([0bc45d5](https://github.com/anddea/revanced-patches/commit/0bc45d52c1f58f68aa89f2d55b57aab3767093d3))
* **YouTube Music - Downloads:** Download songs and playlists to Music's own device files library ([#1884](https://github.com/anddea/revanced-patches/issues/1884)) ([9b4d973](https://github.com/anddea/revanced-patches/commit/9b4d973eb5cd6dab2050c4461b47c686b6acd16a))
* **YouTube Music - Navigation bar components:** Add `Enable glass navigation bar` setting ([60582d4](https://github.com/anddea/revanced-patches/commit/60582d44d539608dec890e03a40a88823110f440))
* **YouTube Music - Third-party lyrics:** Search and prompt ([55aa921](https://github.com/anddea/revanced-patches/commit/55aa9210f76392aab29b1765915410fb5641fdcc))
* **YouTube Music:** Add `Unlock smart downloads` patch ([7ca3120](https://github.com/anddea/revanced-patches/commit/7ca31206a894565356f197a44c83624338be9b5a))
* **YouTube:** Add `Copy text` patch ([361561c](https://github.com/anddea/revanced-patches/commit/361561cdc0e2df3e16491a185eef92349a692740))
* **YouTube:** Add `Disable auto feed refresh` patch ([f470503](https://github.com/anddea/revanced-patches/commit/f470503eb15c80e3f9eccb7e9e0dbb80a0836ed1))
* **YouTube:** Add `Download post images` patch ([5d75658](https://github.com/anddea/revanced-patches/commit/5d756583cabd88d2c8a6a49c58130f6a801b77d7))
* **YouTube:** Add `Feed video actions` patch ([aa0cb82](https://github.com/anddea/revanced-patches/commit/aa0cb8222a68d20a09181345f0dc838f1926e8bb))
* **YouTube:** Add `Picture-in-picture button` patch ([c2a5a59](https://github.com/anddea/revanced-patches/commit/c2a5a59e3226e3e36f5d351ab926271ed00e6bd0))
* **YouTube:** Add `Playback buffer` patch ([c13a079](https://github.com/anddea/revanced-patches/commit/c13a0793b88e04d66e609a5f393d80cb7d39c7f8))
* **YouTube:** Add `Preferred caption language` patch ([6fd3736](https://github.com/anddea/revanced-patches/commit/6fd3736e76826617b71ecdeabb47cbbbe6b0d1b9))
* **YouTube:** Add `Restore original titles` patch ([4578bf9](https://github.com/anddea/revanced-patches/commit/4578bf974b3ab1dedf4ca9d5373f74c9a927c93c))
* **YouTube:** Add `Search comments` patch ([30cc24f](https://github.com/anddea/revanced-patches/commit/30cc24f6d48b9d4320bb7cd3900062b759d3a1bf))
* **YouTube:** Add `Translate live chat` patch ([fd06c13](https://github.com/anddea/revanced-patches/commit/fd06c13ee62d58d95d552b569e85dd7bce5da232))
* **YouTube:** Add `Ungroup notifications` patch ([39fdaf8](https://github.com/anddea/revanced-patches/commit/39fdaf8365021c20b36df0564f95a63a3a34b071))
* **YouTube:** Add `Unlock queue` patch ([6fb6e5c](https://github.com/anddea/revanced-patches/commit/6fb6e5ceaea2f0287d48e6819151c2b7dc33d8cb))
* **YouTube:** Add `Video codec` setting ([15c1976](https://github.com/anddea/revanced-patches/commit/15c19764f3a7442d14b9d65da09ab066b1f7e31d))
* **YouTube:** Add built-in video downloader ([#1883](https://github.com/anddea/revanced-patches/issues/1883)) ([15305a3](https://github.com/anddea/revanced-patches/commit/15305a359d711e4fc661c846bf44508f77397832))
* **YouTube:** Enable `Spoof video streams` and disable `PoToken provider` by default ([e132606](https://github.com/anddea/revanced-patches/commit/e132606016c2ef3b46c32cf297fcbff5063979d4))


### BREAKING CHANGES

* Patches are now migrated to [Reseam](https://reseam.app/download/) patcher

# [5.0.0-dev.7](https://github.com/anddea/revanced-patches/compare/v5.0.0-dev.6...v5.0.0-dev.7) (2026-12-23)


### Features

* Improvements to settings ([24c1665](https://github.com/anddea/revanced-patches/commit/24c1665ae94abd2452bcddc6f5382b64c9241019))
* Improvements to theme settings ([d23864d](https://github.com/anddea/revanced-patches/commit/d23864d416d9f587b10361a195850495223715f7))

# [5.0.0-dev.6](https://github.com/anddea/revanced-patches/compare/v5.0.0-dev.5...v5.0.0-dev.6) (2026-12-22)


### Features

* Add a separate `WebView sign-in` patch ([6a7f83c](https://github.com/anddea/revanced-patches/commit/6a7f83cd990cf65e4f2bae489351c7f2f7d9cbbe))
* Multiple improvements ([#2030](https://github.com/anddea/revanced-patches/issues/2030)) by @COOLak ([446dcdd](https://github.com/anddea/revanced-patches/commit/446dcdd600d10b51c3a8598ff8ed4f5b1ebea3c0))

# [5.0.0-dev.5](https://github.com/anddea/revanced-patches/compare/v5.0.0-dev.4...v5.0.0-dev.5) (2026-12-18)


### Bug Fixes

* **YouTube Music:** Tap and hold to redirect to song version did not work ([a685af8](https://github.com/anddea/revanced-patches/commit/a685af8a5d0baaa25e8562503580b57783b0d229))


### Features

* **YouTube & YouTube Music:** Add `Google WebView` option to `Sign in with` setting alongisde with `GmsCore` and `Reseam Keyring` options ([64f80f5](https://github.com/anddea/revanced-patches/commit/64f80f58d7f99a94703d20c8682cd1aad12c6437))

# [5.0.0-dev.4](https://github.com/anddea/revanced-patches/compare/v5.0.0-dev.3+rewrite...v5.0.0-dev.4) (2026-12-17)


### Bug Fixes

* **YouTube - Hook download actions:** Open the offline library connections with the shared helper ([#1976](https://github.com/anddea/revanced-patches/issues/1976)) ([1a6c869](https://github.com/anddea/revanced-patches/commit/1a6c869634cc5fc5246006f649921e0dee26daee))
* **YouTube - Restore original titles:** Replace titles of the videos of playlists that can be edited ([#1988](https://github.com/anddea/revanced-patches/issues/1988)) ([06033e4](https://github.com/anddea/revanced-patches/commit/06033e4519205bfeccf0197882ecb04b1d84d0ee))
* **YouTube & YouTube Music:** Multiple bug fixes ([3f87d1a](https://github.com/anddea/revanced-patches/commit/3f87d1af34d64fc305579122d33dbace9e1cd6bb))


### Features

* **YouTube - Shorts components:** Add `Hide Lens button` setting ([86d8d6f](https://github.com/anddea/revanced-patches/commit/86d8d6fe12da677f248405c37e2f1d8a7421b99e))
* **YouTube - Toolbar components:** Add `Hide Messages button` setting ([0930770](https://github.com/anddea/revanced-patches/commit/09307706c043e7d327b399089c6054898ee0f1b4))
* **YouTube & YouTube Music - GmsCore support:** Allow to sign in with Google Services, without GmsCore ([ef1f35b](https://github.com/anddea/revanced-patches/commit/ef1f35ba90a4adb3e6e3e8f6b47f3fe294ed400c))
* **YouTube & YouTube Music - Player components:** Add casting settings ([5264d64](https://github.com/anddea/revanced-patches/commit/5264d64500e93d2c6196dc20ad8ef5aec071ecf7))
* **YouTube & YouTube Music - Theme:** Add `Settings card shading` setting ([feeb1e0](https://github.com/anddea/revanced-patches/commit/feeb1e0934fe6095dc51fcb754fbb9f8f46cc22f))
* **YouTube Music:** Add `Unlock smart downloads` patch ([7ca3120](https://github.com/anddea/revanced-patches/commit/7ca31206a894565356f197a44c83624338be9b5a))
* **YouTube:** Add `Video codec` setting ([15c1976](https://github.com/anddea/revanced-patches/commit/15c19764f3a7442d14b9d65da09ab066b1f7e31d))

# [5.0.0-dev.2](https://github.com/anddea/revanced-patches/compare/v5.0.0-dev.1...v5.0.0-dev.2) (2026-12-07)


### Features

* **YouTube & YouTube Music:** Add `Use app theme color` setting for RVX settings ([c809e0c](https://github.com/anddea/revanced-patches/commit/c809e0cde93398b80c35c199a1b8d7672d639535))

# [5.0.0-dev.1](https://github.com/anddea/revanced-patches/compare/v4.4.0-dev.9...v5.0.0-dev.1) (2026-12-02)


### Bug Fixes

* **YouTube - Voice-over translation:** Recover failed audio and gate stale seeks ([#1955](https://github.com/anddea/revanced-patches/issues/1955)) ([0e429b8](https://github.com/anddea/revanced-patches/commit/0e429b849be7b479150f663c34742ada863c021d))
* **YouTube & YouTube Music:** Do not stall requests on a network that drops IPv6 traffic ([#1957](https://github.com/anddea/revanced-patches/issues/1957)) ([d061ba5](https://github.com/anddea/revanced-patches/commit/d061ba534ca95dde8720c83a3d91242f62769e52))


### Code Refactoring

* Migrate to Reseam patcher ([9d2d129](https://github.com/anddea/revanced-patches/commit/9d2d12975c02201dd4bec8e7f5f9b6f8115ae99e))


### Features

* **YouTube  Music:** Add `Apple Music animated artwork` patch ([cb7dc2c](https://github.com/anddea/revanced-patches/commit/cb7dc2c77cf3db688252d5d0eb7a708bdb8e4ab8))
* **YouTube & YouTube Music:** Add `Glass menus` patch ([83b6395](https://github.com/anddea/revanced-patches/commit/83b6395f872e59e7d75532a13ff4a7d3f7aa6950))


### BREAKING CHANGES

* Patches are now migrated to [Reseam](https://reseam.app/download/) patcher

# [4.4.0-dev.9](https://github.com/anddea/revanced-patches/compare/v4.4.0-dev.8...v4.4.0-dev.9) (2026-11-23)


### Bug Fixes

* **YouTube:** Avoid class initialization deadlock between Settings and ExtendedUtils ([#1949](https://github.com/anddea/revanced-patches/issues/1949)) ([60372f9](https://github.com/anddea/revanced-patches/commit/60372f9ba26f55e77921c64afc157559cb73dae4))

# [4.4.0-dev.8](https://github.com/anddea/revanced-patches/compare/v4.4.0-dev.7...v4.4.0-dev.8) (2026-11-20)


### Features

* **YouTube - Navigation bar components:** Add `Swipe to switch navigation tabs` setting ([8a8fd7e](https://github.com/anddea/revanced-patches/commit/8a8fd7ef57b07582f2dba6310a8a466119f368c9))
* **YouTube & YouTube Music - Miniplayer:** Add `Glass miniplayer` setting ([3490171](https://github.com/anddea/revanced-patches/commit/34901711e6cfd5ce99441c0be4f555fa75b8785c))
* **YouTube:** Add `Ungroup notifications` patch ([39fdaf8](https://github.com/anddea/revanced-patches/commit/39fdaf8365021c20b36df0564f95a63a3a34b071))

# [4.4.0-dev.7](https://github.com/anddea/revanced-patches/compare/v4.4.0-dev.6...v4.4.0-dev.7) (2026-11-13)


### Features

* **YouTube - Ambient mode:** Add `Enhanced Ambient mode` setting ([b9fd055](https://github.com/anddea/revanced-patches/commit/b9fd0558abe3dd48d212662322d6d5dd252e6de6))
* **YouTube - Gemini:** Add `Model cascade` and `Ground with Google Search` settings ([a6b946a](https://github.com/anddea/revanced-patches/commit/a6b946a85a710dae050b1b225fe1dc1664b5e6b1))
* **YouTube - Hide action buttons:** Add `Video action bar layout` setting ([0cea098](https://github.com/anddea/revanced-patches/commit/0cea098e251ea90c065ab645e7365e100f42f53d))
* **YouTube - Hide comments components:** Add `Comments carousel filter type` setting ([b1c4ef5](https://github.com/anddea/revanced-patches/commit/b1c4ef5e63facacafc4e7f4465b07f525ea58041))
* **YouTube - Navigation bar components:** Add `Hide status bar` setting ([49a8ad1](https://github.com/anddea/revanced-patches/commit/49a8ad1eb19221d54181d7549dc4cf2bb3a1feb2))
* **YouTube - Seekbar components:** Add `Custom seekbar thumb` setting ([a4cffc2](https://github.com/anddea/revanced-patches/commit/a4cffc2411d965566a1bcfb7d7f884e9bf0f6cf1))
* **YouTube & YouTube Music - Downloads:** Add `Native downloads` setting ([8413dd9](https://github.com/anddea/revanced-patches/commit/8413dd988d58455ddf6bb431e7c91d8c9dd3e4f4))
* **YouTube Music - Navigation bar components:** Add `Enable glass navigation bar` setting ([60582d4](https://github.com/anddea/revanced-patches/commit/60582d44d539608dec890e03a40a88823110f440))

# [4.4.0-dev.6](https://github.com/anddea/revanced-patches/compare/v4.4.0-dev.5...v4.4.0-dev.6) (2026-11-06)


### Features

* **YouTube - Navigation bar components:** Add `Enable glass navigation bar` setting ([6189145](https://github.com/anddea/revanced-patches/commit/618914539aecc6276fbe79d370315fee5a88bf18))

# [4.4.0-dev.5](https://github.com/anddea/revanced-patches/compare/v4.4.0-dev.4...v4.4.0-dev.5) (2026-11-03)


### Features

* **YouTube - Copy text:** Add option to select text of descriptions and posts ([9ecb6b9](https://github.com/anddea/revanced-patches/commit/9ecb6b970b71d14b2f9e4737d7a7d8ce091fc602))
* **YouTube - Navigation bar components:** Add `Watch later` option for `Navigation bar items` setting ([b1151a0](https://github.com/anddea/revanced-patches/commit/b1151a0616f669d294df5cc2bbfc3daf73653a09))
* **YouTube:** Add `Translate live chat` patch ([fd06c13](https://github.com/anddea/revanced-patches/commit/fd06c13ee62d58d95d552b569e85dd7bce5da232))
* **YouTube:** Add `Unlock queue` patch ([6fb6e5c](https://github.com/anddea/revanced-patches/commit/6fb6e5ceaea2f0287d48e6819151c2b7dc33d8cb))

# [4.4.0-dev.4](https://github.com/anddea/revanced-patches/compare/v4.4.0-dev.3...v4.4.0-dev.4) (2026-10-30)


### Bug Fixes

* **YouTube - Hide player buttons:** Hiding fullscreen overlay button in the video player left an empty gap ([36732b2](https://github.com/anddea/revanced-patches/commit/36732b27a2eb7c63c311bb85dcd64c36f252b3b5))
* **YouTube - Hook download actions:** Use YouTube-style icons and check marks in the offline library and player ([#1889](https://github.com/anddea/revanced-patches/issues/1889)) ([a29768f](https://github.com/anddea/revanced-patches/commit/a29768f1cc8b268e4d7977f5829befc77fddc056))
* **YouTube Music - Third-party lyrics:** Normalize LRCLIB title and artist metadata ([#1888](https://github.com/anddea/revanced-patches/issues/1888)) ([6862b24](https://github.com/anddea/revanced-patches/commit/6862b24554ff3fc2196aa893c2d7c4c751741304))
* **YouTube Music:** Last played music state lost after app termination ([8595c10](https://github.com/anddea/revanced-patches/commit/8595c105ad851157ec6325ad44fdbb47b1d26e7b))


### Features

* **YouTube - Navigation bar components:** Add "Navigation bar style" setting ([221112a](https://github.com/anddea/revanced-patches/commit/221112a2cb5c4754ac5f3930118eb91bcabd009c))
* **YouTube:** Add `Download post images` patch ([5d75658](https://github.com/anddea/revanced-patches/commit/5d756583cabd88d2c8a6a49c58130f6a801b77d7))
* **YouTube:** Add `Search comments` patch ([30cc24f](https://github.com/anddea/revanced-patches/commit/30cc24f6d48b9d4320bb7cd3900062b759d3a1bf))

# [4.4.0-dev.3](https://github.com/anddea/revanced-patches/compare/v4.4.0-dev.2...v4.4.0-dev.3) (2026-10-22)


### Bug Fixes

* **YouTube - Copy text:** Failed on older versions ([237b02e](https://github.com/anddea/revanced-patches/commit/237b02e94d2e8c1e80e79b81d3f4a04c951f1ad9))


### Features

* **YouTube - SponsorBlock:** Add support for Shorts ([fcd5a77](https://github.com/anddea/revanced-patches/commit/fcd5a775d65b287ddae4a63468ca6af2f6f309fa))
* **YouTube Music - Downloads:** Download songs and playlists to Music's own device files library ([#1884](https://github.com/anddea/revanced-patches/issues/1884)) ([9b4d973](https://github.com/anddea/revanced-patches/commit/9b4d973eb5cd6dab2050c4461b47c686b6acd16a))
* **YouTube:** Add `Feed video actions` patch ([aa0cb82](https://github.com/anddea/revanced-patches/commit/aa0cb8222a68d20a09181345f0dc838f1926e8bb))
* **YouTube:** Add built-in video downloader ([#1883](https://github.com/anddea/revanced-patches/issues/1883)) ([15305a3](https://github.com/anddea/revanced-patches/commit/15305a359d711e4fc661c846bf44508f77397832))

# [4.4.0-dev.2](https://github.com/anddea/revanced-patches/compare/v4.4.0-dev.1...v4.4.0-dev.2) (2026-10-16)


### Bug Fixes

* **YouTube - Voice-over translation:** Keep completed audio stopped ([#1868](https://github.com/anddea/revanced-patches/issues/1868)) ([ed2641a](https://github.com/anddea/revanced-patches/commit/ed2641a6ab83444a207ee1d3da1a21aae6896268))


### Features

* **YouTube:** Add `Copy text` patch ([361561c](https://github.com/anddea/revanced-patches/commit/361561cdc0e2df3e16491a185eef92349a692740))
* **YouTube:** Add `Picture-in-picture button` patch ([c2a5a59](https://github.com/anddea/revanced-patches/commit/c2a5a59e3226e3e36f5d351ab926271ed00e6bd0))
* **YouTube:** Add `Preferred caption language` patch ([6fd3736](https://github.com/anddea/revanced-patches/commit/6fd3736e76826617b71ecdeabb47cbbbe6b0d1b9))

# [4.4.0-dev.1](https://github.com/anddea/revanced-patches/compare/v4.3.1-dev.1...v4.4.0-dev.1) (2026-10-14)


### Bug Fixes

* **YouTube - Voice over translation:** Unblock finished livestreams and resume video when translation is unavailable ([#1860](https://github.com/anddea/revanced-patches/issues/1860)) ([9b2b192](https://github.com/anddea/revanced-patches/commit/9b2b19296a963c1eea346c8cb63519c7833bbace)), closes [#1806](https://github.com/anddea/revanced-patches/issues/1806)
* **YouTube & YT Music - GmsCore support:** Fix notification registration for patched app ([87b1fec](https://github.com/anddea/revanced-patches/commit/87b1fecfaecf67bd1578f91fd9dc4bb503357085))
* **YouTube:** Fix overlay buttons and partially applied settings on YouTube v21.39 ([#1854](https://github.com/anddea/revanced-patches/issues/1854)) ([e669864](https://github.com/anddea/revanced-patches/commit/e66986468fdaf5684d7b983e4b873dd1ed8017ae))


### Features

* Add experimental support for `YouTube v21.39.525` and `YouTube Music v9.40.51` ([#1849](https://github.com/anddea/revanced-patches/issues/1849)) ([774dc60](https://github.com/anddea/revanced-patches/commit/774dc60f4ef2459bcdd2046d88115da9078b9fb0))
* **YouTube - Gemini:** Add spoken word highlighting to video subtitles ([#1857](https://github.com/anddea/revanced-patches/issues/1857)) ([21cb5f8](https://github.com/anddea/revanced-patches/commit/21cb5f830cc3ff2484d072040ba7f663190df497))
* **YouTube - Hide feed components:** Add `Hide live streams` setting ([ebb1941](https://github.com/anddea/revanced-patches/commit/ebb1941d8907482f4e105674155f125edde611ea))
* **YouTube - Seekbar components:** Add double tap gesture to show remaining time with timestamp info enabled ([18810e4](https://github.com/anddea/revanced-patches/commit/18810e45372236f97311bbfccd0597fc5b315528))
* **YouTube - Swipe controls:** Add `Volume boost` setting ([6778382](https://github.com/anddea/revanced-patches/commit/6778382a0796996b035b0c77fb457450ff6872e2))
* **YouTube - Voice over translation:** Allow canceling pending translation on second VOT button tap ([#1863](https://github.com/anddea/revanced-patches/issues/1863)) ([c00e98c](https://github.com/anddea/revanced-patches/commit/c00e98cf3799efca12ba883b9082cc21ba413842))
* **YouTube & YT Music:** Add `Skip silence` patch ([0bc45d5](https://github.com/anddea/revanced-patches/commit/0bc45d52c1f58f68aa89f2d55b57aab3767093d3))
* **YouTube Music - Third-party lyrics:** Search and prompt ([55aa921](https://github.com/anddea/revanced-patches/commit/55aa9210f76392aab29b1765915410fb5641fdcc))
* **YouTube:** Add `Disable auto feed refresh` patch ([f470503](https://github.com/anddea/revanced-patches/commit/f470503eb15c80e3f9eccb7e9e0dbb80a0836ed1))
* **YouTube:** Add `Playback buffer` patch ([c13a079](https://github.com/anddea/revanced-patches/commit/c13a0793b88e04d66e609a5f393d80cb7d39c7f8))
* **YouTube:** Add `Restore original titles` patch ([4578bf9](https://github.com/anddea/revanced-patches/commit/4578bf974b3ab1dedf4ca9d5373f74c9a927c93c))
* **YouTube:** Enable `Spoof video streams` and disable `PoToken provider` by default ([e132606](https://github.com/anddea/revanced-patches/commit/e132606016c2ef3b46c32cf297fcbff5063979d4))

## [4.3.1-dev.1](https://github.com/anddea/revanced-patches/compare/v4.3.0...v4.3.1-dev.1) (2026-09-28)


### Bug Fixes

* **YouTube - Voice over translation:** Prevent translated audio from starting while video is paused ([#1832](https://github.com/anddea/revanced-patches/issues/1832)) ([7522fe2](https://github.com/anddea/revanced-patches/commit/7522fe2dbb20474b210048a97940ebf123a04e4a))

# [4.3.0](https://github.com/anddea/revanced-patches/compare/v4.2.0...v4.3.0) (2026-09-28)


### Bug Fixes

* **YouTube - Custom branding:** Avoid quadratic Android DOM scans ([#1793](https://github.com/anddea/revanced-patches/issues/1793)) ([7ee0d35](https://github.com/anddea/revanced-patches/commit/7ee0d35726dd0bfc1eebd7bf535b9e4eaa07d465))
* **YouTube - Disable sign in to TV popup:** Support newer versions ([9cd8c3a](https://github.com/anddea/revanced-patches/commit/9cd8c3a8c5f7e326a1ab358cf2fc6b300464f9b4))
* **YouTube - Override YouTube Music buttons:** App can crash on devices with an OEM media route provider ([81f043d](https://github.com/anddea/revanced-patches/commit/81f043df512abdd5224ea3baad5739e83d2963e8))
* **YouTube - Remove background playback restrictions:** `Disable Shorts background play` did not work for some versions ([dc72673](https://github.com/anddea/revanced-patches/commit/dc726730f67c3c6f397c4b318b42bef3de2ddf45))
* **YouTube - Sanitize sharing links:** Update sanitation logic ([5c36c12](https://github.com/anddea/revanced-patches/commit/5c36c1214e1cc37ff4583986c50c348a1e14f813))
* **YouTube - Shorts components:** Fix custom actions issues for server-side rendered flyout menu ([aa99f45](https://github.com/anddea/revanced-patches/commit/aa99f45fdd2de58cbf137e6debb7ab3a959f1974))
* **YouTube - Shorts components:** Shorts autoplay setting was ignored ([399f3ce](https://github.com/anddea/revanced-patches/commit/399f3ce0bf0f3809ae1df41c0b58573243e64097))
* **YouTube - Theme:** Keep player scrims and ambient colors stock ([cdfa8bc](https://github.com/anddea/revanced-patches/commit/cdfa8bcec99bed483e235513dcfd3c4889fd440c))
* **YouTube - Toolbar components:** `Hide search term thumbnails` did not work for newer app versions ([6e2568a](https://github.com/anddea/revanced-patches/commit/6e2568ac53b2aa31eaa02e8cce855c89e0fb917c))
* **YouTube - Video playback:** Shorts custom speed did not work for `v21+` ([0ffa062](https://github.com/anddea/revanced-patches/commit/0ffa062697d22499b173a5a5b1e058babb93d3e4))
* **YouTube - Visual preferences icons:** Move Gemini icon to RVX section ([4da593e](https://github.com/anddea/revanced-patches/commit/4da593ed1c610fa0218d43f2dbb684c3f08fb88a))
* **YouTube - Voice over translation:** Fix translation pausing and background playback ([#1817](https://github.com/anddea/revanced-patches/issues/1817)) ([b750077](https://github.com/anddea/revanced-patches/commit/b750077be6207002a8141ea29cb9e268af6440aa))
* **YouTube - Voice Over Translation:** Some improvements + add other providers ([6941b05](https://github.com/anddea/revanced-patches/commit/6941b053a946501b9e4f84a8f2f2f846ef8c06d5))
* **YouTube & YouTube Music - Custom branding:** App disappeared from recent apps screen when custom icon was selected ([56da447](https://github.com/anddea/revanced-patches/commit/56da44734a7b1b8b98fd2ba4c9a49b7e09ecf00e))
* **YouTube & YouTube Music - Theme:** Theme was not always applied to the splash screen ([53966bd](https://github.com/anddea/revanced-patches/commit/53966bd11e1f99a4c576088b2719112156a1edbc))
* **YouTube Music:** `Enable landscape mode` did not work in `v9.15` ([7bbef16](https://github.com/anddea/revanced-patches/commit/7bbef1676682a49b8cc9db0701262f33b86c1710))
* **YouTube Music:** Multiline settings did not act like multiline ([e3f27fb](https://github.com/anddea/revanced-patches/commit/e3f27fb020b4039252100aeac4f78d2aa39da597))
* **YouTube:** `Show advanced video quality menu` did not work in newer versions ([f534867](https://github.com/anddea/revanced-patches/commit/f5348678cdacd475a1c006b5125a770015c9b106))
* **YouTube:** Restore external downloader PiP guard on 21.04+ ([#1786](https://github.com/anddea/revanced-patches/issues/1786)) ([f8992a5](https://github.com/anddea/revanced-patches/commit/f8992a55904a6142eb681d83ccb1a6d16c2899b7))
* **YouTube:** Videos playing in feed intermittently disappeared during playback ([f83797a](https://github.com/anddea/revanced-patches/commit/f83797aa03f922bc2bfeb6d9158a0c2ebd9ad9bd))


### Features

* **YouTube - Comments components:** Add `Hide category bar in comments` setting ([29f08a4](https://github.com/anddea/revanced-patches/commit/29f08a4e2e7741f3da07f7e1da1fce108b318805))
* **YouTube - Hide feed components:** Add `AI channel filter` settings ([2627f01](https://github.com/anddea/revanced-patches/commit/2627f01296f3b149eda7275af64a75c32bb7cd79))
* **YouTube - Hide feed components:** Add `Report AI channel` video menu entry ([16fe126](https://github.com/anddea/revanced-patches/commit/16fe126d5ca703d4adae4490c3eb9f6695848ac3))
* **YouTube - Hide player buttons:** Add option to change the player control buttons background opacity ([55f0c14](https://github.com/anddea/revanced-patches/commit/55f0c1462419b65bf067c2c4e18cd6b9a029b889))
* **YouTube - Navigation bar components:** Add `Navigation bar order` and `Show Search` settings ([61452b4](https://github.com/anddea/revanced-patches/commit/61452b4323382e9e5ccd4bc2e3542b191fe8b442))
* **YouTube - Navigation bar components:** Use a different method to `Disable translucent status bar` ([e5566e0](https://github.com/anddea/revanced-patches/commit/e5566e0e1abfc409184b16229d7cb35255a197f2))
* **YouTube - Overlay buttons:** Add `Channel ad whitelist` ([b217f6b](https://github.com/anddea/revanced-patches/commit/b217f6bcc00396982f0366039b92834296966bc0))
* **YouTube - Overlay buttons:** Add `Seekbar loop segment` setting ([1f69326](https://github.com/anddea/revanced-patches/commit/1f6932658379c54ef0ff04147bad35b351010e31))
* **YouTube - Overlay buttons:** Add support for new player style, and add `Restore old player button style` setting ([f17c455](https://github.com/anddea/revanced-patches/commit/f17c4555e9ff301adadb58b39ef51a1bbdd99683))
* **YouTube - Remove background playback restrictions:** Add `Auto pause when device is locked` setting ([5a0c6c5](https://github.com/anddea/revanced-patches/commit/5a0c6c5704405811566a6639216086b7a5f9b1b9))
* **YouTube - Remove background playback restrictions:** Prevent paused videos from auto-resuming after returning to app ([e5a5858](https://github.com/anddea/revanced-patches/commit/e5a5858f4c7c61a66f468601029d45d25f5df95f))
* **YouTube - Seekbar components:** Add `Enable fullscreen large seekbar` setting ([5776acc](https://github.com/anddea/revanced-patches/commit/5776accf8df3ac01c9b19815137207aab1977159))
* **YouTube - Shorts components:** Add `Hide Save button` setting ([78470f2](https://github.com/anddea/revanced-patches/commit/78470f24aa5fdfaf6dc38722a1d6edc120aeb0c4))
* **YouTube - Swipe controls:** Add `Disable pinch-to-zoom gesture` setting ([ddeb07e](https://github.com/anddea/revanced-patches/commit/ddeb07e1ac80db234a16daac56303f1723670fab))
* **YouTube - Swipe controls:** Add `Left|Right|Top|Bottom swipe gesture` settings ([f2d85f2](https://github.com/anddea/revanced-patches/commit/f2d85f25d821fbedb2b0163b54ef4034ebe43d55))
* **YouTube - Swipe controls:** Add separate `Horizontal swipe area` and `Vertical swipe area` settings ([b7215c7](https://github.com/anddea/revanced-patches/commit/b7215c7a9215b31e0259e4900ee8ea7b7f81d009))
* **YouTube - Theme:** Add `Change foreground color` setting (`v20+`) ([664a85a](https://github.com/anddea/revanced-patches/commit/664a85a084a91f05ff835fd5632afec02b8c89df))
* **YouTube - Theme:** Add `Disable system splash` setting ([7394b74](https://github.com/anddea/revanced-patches/commit/7394b74b2bb5977de4c55b138f3d62c2daa7bfdd))
* **YouTube - Theme:** Add `Notification dot color` setting ([3e70db4](https://github.com/anddea/revanced-patches/commit/3e70db49dad41bb0db30299a9ea724e1f2882302))
* **YouTube - Theme:** Replace `Disable splash animation` with `Splash screen style` ([40b184d](https://github.com/anddea/revanced-patches/commit/40b184de0a3326ac8cff252a80374944a6b82fba))
* **YouTube - Toolbar components:** Add `Add to queue and open queue` button in WebView channel search results ([12a2ab4](https://github.com/anddea/revanced-patches/commit/12a2ab476cbde6c9fbaebad1e2fb5c4f710e1662))
* **YouTube - Toolbar components:** Add `Apply settings button action to You tab` setting ([83e6aaf](https://github.com/anddea/revanced-patches/commit/83e6aaf162f0a3c1111325946445c2241e1077de))
* **YouTube - Toolbar components:** Hide search button everywhere when `Hide search button` is enabled ([e6900bd](https://github.com/anddea/revanced-patches/commit/e6900bd35d3649b2377424ae3031e829ff88f331))
* **YouTube - Toolbar components:** Hide the search bar back button in search results screen ([138e89a](https://github.com/anddea/revanced-patches/commit/138e89a42da33738d9d6b21fef6a20dc9488474b))
* **YouTube - Video playback:** Add `Default playback audio pitch` setting ([8db1c08](https://github.com/anddea/revanced-patches/commit/8db1c081fcd680157ea81ca8e1e75558a159db44))
* **YouTube - Video playback:** Add `Edit custom audio pitch presets` setting ([6755742](https://github.com/anddea/revanced-patches/commit/675574296a63cb6967dc2f86db5d69a80f13659c))
* **YouTube - Video playback:** Add `Force HDR video` setting ([5abbc44](https://github.com/anddea/revanced-patches/commit/5abbc44363cd605adabd4431ad3e0311bd90eb3d))
* **YouTube - Voice Over Translation:** Add `Fetch latest proxy server` setting, and never update proxy worker host automatically ([c3bd938](https://github.com/anddea/revanced-patches/commit/c3bd938f28981c65580070ebda5ee4f508481b7e))
* **YouTube - Voice Over Translation:** Add `Pause video while preparing translation` setting ([03af205](https://github.com/anddea/revanced-patches/commit/03af2055e726fa5181ea38b6c9227df842b4d996))
* **YouTube - Voice over translation:** Automatic translation with startup pause ([#1806](https://github.com/anddea/revanced-patches/issues/1806)) ([925b160](https://github.com/anddea/revanced-patches/commit/925b1608051d174c1d694776ba30ce140782834e))
* **YouTube & YouTube Music - Custom branding:** Add `Use as system splash` setting, add `Theme` patch options ([8e04b31](https://github.com/anddea/revanced-patches/commit/8e04b31968f9829b2e8da37f40b98784be6255ea))
* **YouTube & YouTube Music - Custom branding:** Bring back `appIcon` patch option ([90b05f3](https://github.com/anddea/revanced-patches/commit/90b05f3af1452b45b8aee07521a333bcd8d4115a))
* **YouTube & YouTube Music - Custom branding:** Make existing `Splash screen style` for YouTube and `Disable Cairo splash animation` for YT Music work for custom selected app icons ([4b9e566](https://github.com/anddea/revanced-patches/commit/4b9e566f28592db21ca72ca35874ad8967ab1ca8))
* **YouTube & YouTube Music - Custom branding:** Support dynamic optional files in user-provided custom icon folders ([8f11517](https://github.com/anddea/revanced-patches/commit/8f115174d89d59f5cd45284a1b390c6e5cdfa470))
* **YouTube & YouTube Music - Settings:** Add `RVX settings name` setting ([c080920](https://github.com/anddea/revanced-patches/commit/c0809205552540163aa9c23cb3e76e34bba74dfa))
* **YouTube & YouTube Music - Spoof video streams:** Make `TV Simply` available in signed-out or incognito mode by generating a PoToken ([d1a2959](https://github.com/anddea/revanced-patches/commit/d1a295995057daf0c703f92a3e50f51531346c8c))
* **YouTube & YouTube Music - Theme:** Add `precompileLegacyThemes` patch option ([739a4de](https://github.com/anddea/revanced-patches/commit/739a4de66ea5ab9293aeb4ac05fc6efe83b94483))
* **YouTube & YouTube Music - Theme:** Add `Splash animation size` setting ([a75e79f](https://github.com/anddea/revanced-patches/commit/a75e79f7604f4fb9181575cc4a0bc0c78fdd761e))
* **YouTube & YouTube Music - Theme:** Add in-app settings for `Theme` patch ([20817e7](https://github.com/anddea/revanced-patches/commit/20817e7544e08dc0db1b2d3812bde7e9e11cb9cf))
* **YouTube & YouTube Music:** Add `App refresh rate` patch ([1ee9116](https://github.com/anddea/revanced-patches/commit/1ee91163159390ade48989a790e0e6f3829f9d9f))
* **YouTube & YouTube Music:** Add `PoToken provider` patch ([2b8d4fa](https://github.com/anddea/revanced-patches/commit/2b8d4fa51602bac4f1972224b00e7c483d618602))
* **YouTube & YouTube Music:** Add sliders to settings, add `Show summaries for slider settings` setting ([58e6508](https://github.com/anddea/revanced-patches/commit/58e65084a0f5b100d9c5a116670d9a0423ebdbad))
* **YouTube & YouTube Music:** Remove `Material You` patch, merge it with `Theme` patch ([a8eb12c](https://github.com/anddea/revanced-patches/commit/a8eb12cf27b073aed3a5d688a386aefd1c34bbd0))
* **YouTube & YouTube Music:** Replace old `Custom branding name`, `Custom branding icon`, and `Custom header` patches with `Custom branding` with in-app settings ([289be0b](https://github.com/anddea/revanced-patches/commit/289be0b8bead600d4182c1e7132cf05f6daf7e9e))
* **YouTube Music - Flyout menu components:** Add `Override Download menu` setting ([deb3fdc](https://github.com/anddea/revanced-patches/commit/deb3fdc761dbbd2404c3205a224108759b92faa7))
* **YouTube Music - Player components:** Add `Change navigation bar color` setting ([fdac1be](https://github.com/anddea/revanced-patches/commit/fdac1be57105b525cacea2f2cdc263101e9b367f))
* **YouTube Music - Spoof app version:** Prolong the life of the `v6.20+` app versions for just a little while longer ([4459eb1](https://github.com/anddea/revanced-patches/commit/4459eb193e95e13d420b7be05670098d7d0f97b6))
* **YouTube Music - Third-party lyrics:** Add syllable lyrics, new providers, romanized lyrics, mediasession lyrics, miniplayer lyrics ([926b0f2](https://github.com/anddea/revanced-patches/commit/926b0f269b4cb1b5401e1b07baee6480410f9665))
* **YouTube Music:** Add offline audio downloads ([b262096](https://github.com/anddea/revanced-patches/commit/b262096b243584374c7bcfd2fd8451a7418c4ee6))
* **YouTube:** Add "Enable tablet layout in player" setting ([395dea3](https://github.com/anddea/revanced-patches/commit/395dea319d4bb82e29bd455dd671cac91bd129f6))
* **YouTube:** Add `Back press in feed` setting ([f77c687](https://github.com/anddea/revanced-patches/commit/f77c6872ba9174f12e91b16f5d2a0dbc72bec1a6))
* **YouTube:** Add `Disable playlist autoplay` patch ([ccd053b](https://github.com/anddea/revanced-patches/commit/ccd053b93347dcf01af947a578287633f7a38587))
* **YouTube:** Add `Disable scrolling speed limit` patch ([727a65f](https://github.com/anddea/revanced-patches/commit/727a65f1926a7134c61138cef814344c37e71f8f))
* **YouTube:** Add `Fullscreen video scale` patch ([9e91f8e](https://github.com/anddea/revanced-patches/commit/9e91f8e422ff146ff2d9aba1152000f1a7b78d4e))
* **YouTube:** Add `Gemini` patch and `Search settings with Gemini` setting ([6fcbc7b](https://github.com/anddea/revanced-patches/commit/6fcbc7bcd3768804416b439d23520c226c3d5e8a))
* **YouTube:** Add `Open channel of live avatar` patch ([1b6a062](https://github.com/anddea/revanced-patches/commit/1b6a062cb2dbbb42521d145f5a4fc635517bba7e))
* **YouTube:** Add `Remember livestream playback position` patch ([b544bb2](https://github.com/anddea/revanced-patches/commit/b544bb27a2555329b356598a310e5b8d7ea73219))
* **YouTube:** Add `Save to Watch later` settings ([71b0b06](https://github.com/anddea/revanced-patches/commit/71b0b06cf9b45436d87cafa27dee8330c741eb29))
* **YouTube:** Enable `Theme` patch by default ([3115dfd](https://github.com/anddea/revanced-patches/commit/3115dfdd029866399ba93f6c93fdd07cddb1150e))
* **YouTube:** Replace `Disable translucent status bar` with `Status bar translucency` setting ([8fe6ef2](https://github.com/anddea/revanced-patches/commit/8fe6ef2e4b4d4741f18d1818ab5d5378408ca23c))
* **YouTube:** Replace `Enter fullscreen mode when video starts` with `Open videos in fullscreen mode` setting ([57320eb](https://github.com/anddea/revanced-patches/commit/57320ebfe5698eba9219b70c6c0ffd84936539a3))
* **YouTube:** Replace `Hook YouTube Music actions` with `Override YouTube Music buttons` patch ([2dd90e2](https://github.com/anddea/revanced-patches/commit/2dd90e2dfeb14f50ea5ebb2b158fca29e225c1fa))

# [4.3.0-dev.8](https://github.com/anddea/revanced-patches/compare/v4.3.0-dev.7...v4.3.0-dev.8) (2026-09-25)


### Bug Fixes

* **YouTube - Override YouTube Music buttons:** App can crash on devices with an OEM media route provider ([81f043d](https://github.com/anddea/revanced-patches/commit/81f043df512abdd5224ea3baad5739e83d2963e8))
* **YouTube - Voice over translation:** Fix translation pausing and background playback ([#1817](https://github.com/anddea/revanced-patches/issues/1817)) ([b750077](https://github.com/anddea/revanced-patches/commit/b750077be6207002a8141ea29cb9e268af6440aa))


### Features

* **YouTube - Overlay buttons:** Add `Channel ad whitelist` ([b217f6b](https://github.com/anddea/revanced-patches/commit/b217f6bcc00396982f0366039b92834296966bc0))
* **YouTube - Overlay buttons:** Add support for new player style, and add `Restore old player button style` setting ([f17c455](https://github.com/anddea/revanced-patches/commit/f17c4555e9ff301adadb58b39ef51a1bbdd99683))
* **YouTube - Toolbar components:** Hide search button everywhere when `Hide search button` is enabled ([e6900bd](https://github.com/anddea/revanced-patches/commit/e6900bd35d3649b2377424ae3031e829ff88f331))
* **YouTube Music - Third-party lyrics:** Add syllable lyrics, new providers, romanized lyrics, mediasession lyrics, miniplayer lyrics ([926b0f2](https://github.com/anddea/revanced-patches/commit/926b0f269b4cb1b5401e1b07baee6480410f9665))
* **YouTube Music:** Add offline audio downloads ([b262096](https://github.com/anddea/revanced-patches/commit/b262096b243584374c7bcfd2fd8451a7418c4ee6))

# [4.3.0-dev.7](https://github.com/anddea/revanced-patches/compare/v4.3.0-dev.6...v4.3.0-dev.7) (2026-09-18)


### Bug Fixes

* **YouTube Music:** `Enable landscape mode` did not work in `v9.15` ([7bbef16](https://github.com/anddea/revanced-patches/commit/7bbef1676682a49b8cc9db0701262f33b86c1710))
* **YouTube:** Videos playing in feed intermittently disappeared during playback ([f83797a](https://github.com/anddea/revanced-patches/commit/f83797aa03f922bc2bfeb6d9158a0c2ebd9ad9bd))


### Features

* **YouTube - Comments components:** Add `Hide category bar in comments` setting ([29f08a4](https://github.com/anddea/revanced-patches/commit/29f08a4e2e7741f3da07f7e1da1fce108b318805))
* **YouTube - Hide feed components:** Add `Report AI channel` video menu entry ([16fe126](https://github.com/anddea/revanced-patches/commit/16fe126d5ca703d4adae4490c3eb9f6695848ac3))
* **YouTube - Swipe controls:** Add `Left|Right|Top|Bottom swipe gesture` settings ([f2d85f2](https://github.com/anddea/revanced-patches/commit/f2d85f25d821fbedb2b0163b54ef4034ebe43d55))
* **YouTube - Theme:** Add `Disable system splash` setting ([7394b74](https://github.com/anddea/revanced-patches/commit/7394b74b2bb5977de4c55b138f3d62c2daa7bfdd))
* **YouTube - Toolbar components:** Add `Apply settings button action to You tab` setting ([83e6aaf](https://github.com/anddea/revanced-patches/commit/83e6aaf162f0a3c1111325946445c2241e1077de))
* **YouTube - Video playback:** Add `Edit custom audio pitch presets` setting ([6755742](https://github.com/anddea/revanced-patches/commit/675574296a63cb6967dc2f86db5d69a80f13659c))
* **YouTube - Voice over translation:** Automatic translation with startup pause ([#1806](https://github.com/anddea/revanced-patches/issues/1806)) ([925b160](https://github.com/anddea/revanced-patches/commit/925b1608051d174c1d694776ba30ce140782834e))
* **YouTube & YouTube Music - Custom branding:** Bring back `appIcon` patch option ([90b05f3](https://github.com/anddea/revanced-patches/commit/90b05f3af1452b45b8aee07521a333bcd8d4115a))
* **YouTube & YouTube Music - Theme:** Add `precompileLegacyThemes` patch option ([739a4de](https://github.com/anddea/revanced-patches/commit/739a4de66ea5ab9293aeb4ac05fc6efe83b94483))
* **YouTube:** Add `Remember livestream playback position` patch ([b544bb2](https://github.com/anddea/revanced-patches/commit/b544bb27a2555329b356598a310e5b8d7ea73219))
* **YouTube:** Replace `Disable translucent status bar` with `Status bar translucency` setting ([8fe6ef2](https://github.com/anddea/revanced-patches/commit/8fe6ef2e4b4d4741f18d1818ab5d5378408ca23c))
* **YouTube:** Replace `Enter fullscreen mode when video starts` with `Open videos in fullscreen mode` setting ([57320eb](https://github.com/anddea/revanced-patches/commit/57320ebfe5698eba9219b70c6c0ffd84936539a3))

# [4.3.0-dev.6](https://github.com/anddea/revanced-patches/compare/v4.3.0-dev.5...v4.3.0-dev.6) (2026-09-11)


### Bug Fixes

* **YouTube - Custom branding:** Avoid quadratic Android DOM scans ([#1793](https://github.com/anddea/revanced-patches/issues/1793)) ([7ee0d35](https://github.com/anddea/revanced-patches/commit/7ee0d35726dd0bfc1eebd7bf535b9e4eaa07d465))
* **YouTube - Remove background playback restrictions:** `Disable Shorts background play` did not work for some versions ([dc72673](https://github.com/anddea/revanced-patches/commit/dc726730f67c3c6f397c4b318b42bef3de2ddf45))
* **YouTube - Sanitize sharing links:** Update sanitation logic ([5c36c12](https://github.com/anddea/revanced-patches/commit/5c36c1214e1cc37ff4583986c50c348a1e14f813))
* **YouTube - Video playback:** Shorts custom speed did not work for `v21+` ([0ffa062](https://github.com/anddea/revanced-patches/commit/0ffa062697d22499b173a5a5b1e058babb93d3e4))
* **YouTube - Voice Over Translation:** Some improvements + add other providers ([6941b05](https://github.com/anddea/revanced-patches/commit/6941b053a946501b9e4f84a8f2f2f846ef8c06d5))
* **YouTube:** `Show advanced video quality menu` did not work in newer versions ([f534867](https://github.com/anddea/revanced-patches/commit/f5348678cdacd475a1c006b5125a770015c9b106))
* **YouTube:** Restore external downloader PiP guard on 21.04+ ([#1786](https://github.com/anddea/revanced-patches/issues/1786)) ([f8992a5](https://github.com/anddea/revanced-patches/commit/f8992a55904a6142eb681d83ccb1a6d16c2899b7))


### Features

* **YouTube - Hide player buttons:** Add option to change the player control buttons background opacity ([55f0c14](https://github.com/anddea/revanced-patches/commit/55f0c1462419b65bf067c2c4e18cd6b9a029b889))
* **YouTube - Remove background playback restrictions:** Add `Auto pause when device is locked` setting ([5a0c6c5](https://github.com/anddea/revanced-patches/commit/5a0c6c5704405811566a6639216086b7a5f9b1b9))
* **YouTube - Toolbar components:** Hide the search bar back button in search results screen ([138e89a](https://github.com/anddea/revanced-patches/commit/138e89a42da33738d9d6b21fef6a20dc9488474b))
* **YouTube & YouTube Music:** Add `App refresh rate` patch ([1ee9116](https://github.com/anddea/revanced-patches/commit/1ee91163159390ade48989a790e0e6f3829f9d9f))
* **YouTube:** Add `Disable scrolling speed limit` patch ([727a65f](https://github.com/anddea/revanced-patches/commit/727a65f1926a7134c61138cef814344c37e71f8f))

# [4.3.0-dev.5](https://github.com/anddea/revanced-patches/compare/v4.3.0-dev.4...v4.3.0-dev.5) (2026-09-04)


### Bug Fixes

* **YouTube - Shorts components:** Shorts autoplay setting was ignored ([399f3ce](https://github.com/anddea/revanced-patches/commit/399f3ce0bf0f3809ae1df41c0b58573243e64097))


### Features

* **YouTube - Hide feed components:** Add `AI channel filter` settings ([2627f01](https://github.com/anddea/revanced-patches/commit/2627f01296f3b149eda7275af64a75c32bb7cd79))
* **YouTube - Swipe controls:** Add `Disable pinch-to-zoom gesture` setting ([ddeb07e](https://github.com/anddea/revanced-patches/commit/ddeb07e1ac80db234a16daac56303f1723670fab))
* **YouTube - Theme:** Add `Notification dot color` setting ([3e70db4](https://github.com/anddea/revanced-patches/commit/3e70db49dad41bb0db30299a9ea724e1f2882302))
* **YouTube - Video playback:** Add `Force HDR video` setting ([5abbc44](https://github.com/anddea/revanced-patches/commit/5abbc44363cd605adabd4431ad3e0311bd90eb3d))
* **YouTube - Voice Over Translation:** Add `Fetch latest proxy server` setting, and never update proxy worker host automatically ([c3bd938](https://github.com/anddea/revanced-patches/commit/c3bd938f28981c65580070ebda5ee4f508481b7e))
* **YouTube - Voice Over Translation:** Add `Pause video while preparing translation` setting ([03af205](https://github.com/anddea/revanced-patches/commit/03af2055e726fa5181ea38b6c9227df842b4d996))
* **YouTube & YouTube Music - Custom branding:** Add `Use as system splash` setting, add `Theme` patch options ([8e04b31](https://github.com/anddea/revanced-patches/commit/8e04b31968f9829b2e8da37f40b98784be6255ea))
* **YouTube & YouTube Music - Settings:** Add `RVX settings name` setting ([c080920](https://github.com/anddea/revanced-patches/commit/c0809205552540163aa9c23cb3e76e34bba74dfa))
* **YouTube & YouTube Music:** Add `PoToken provider` patch ([2b8d4fa](https://github.com/anddea/revanced-patches/commit/2b8d4fa51602bac4f1972224b00e7c483d618602))
* **YouTube:** Add `Disable playlist autoplay` patch ([ccd053b](https://github.com/anddea/revanced-patches/commit/ccd053b93347dcf01af947a578287633f7a38587))
* **YouTube:** Add `Open channel of live avatar` patch ([1b6a062](https://github.com/anddea/revanced-patches/commit/1b6a062cb2dbbb42521d145f5a4fc635517bba7e))
* **YouTube:** Add `Save to Watch later` settings ([71b0b06](https://github.com/anddea/revanced-patches/commit/71b0b06cf9b45436d87cafa27dee8330c741eb29))

# [4.3.0-dev.4](https://github.com/anddea/revanced-patches/compare/v4.3.0-dev.3...v4.3.0-dev.4) (2026-08-28)


### Bug Fixes

* **YouTube - Visual preferences icons:** Move Gemini icon to RVX section ([4da593e](https://github.com/anddea/revanced-patches/commit/4da593ed1c610fa0218d43f2dbb684c3f08fb88a))

# [4.3.0-dev.3](https://github.com/anddea/revanced-patches/compare/v4.3.0-dev.2...v4.3.0-dev.3) (2026-08-28)


### Bug Fixes

* **YouTube - Disable sign in to TV popup:** Support newer versions ([9cd8c3a](https://github.com/anddea/revanced-patches/commit/9cd8c3a8c5f7e326a1ab358cf2fc6b300464f9b4))
* **YouTube - Theme:** Keep player scrims and ambient colors stock ([cdfa8bc](https://github.com/anddea/revanced-patches/commit/cdfa8bcec99bed483e235513dcfd3c4889fd440c))
* **YouTube - Toolbar components:** `Hide search term thumbnails` did not work for newer app versions ([6e2568a](https://github.com/anddea/revanced-patches/commit/6e2568ac53b2aa31eaa02e8cce855c89e0fb917c))
* **YouTube & YouTube Music - Custom branding:** App disappeared from recent apps screen when custom icon was selected ([56da447](https://github.com/anddea/revanced-patches/commit/56da44734a7b1b8b98fd2ba4c9a49b7e09ecf00e))
* **YouTube & YouTube Music - Theme:** Theme was not always applied to the splash screen ([53966bd](https://github.com/anddea/revanced-patches/commit/53966bd11e1f99a4c576088b2719112156a1edbc))


### Features

* **YouTube - Overlay buttons:** Add `Seekbar loop segment` setting ([1f69326](https://github.com/anddea/revanced-patches/commit/1f6932658379c54ef0ff04147bad35b351010e31))
* **YouTube - Seekbar components:** Add `Enable fullscreen large seekbar` setting ([5776acc](https://github.com/anddea/revanced-patches/commit/5776accf8df3ac01c9b19815137207aab1977159))
* **YouTube - Theme:** Add `Change foreground color` setting (`v20+`) ([664a85a](https://github.com/anddea/revanced-patches/commit/664a85a084a91f05ff835fd5632afec02b8c89df))
* **YouTube & YouTube Music - Custom branding:** Make existing `Splash screen style` for YouTube and `Disable Cairo splash animation` for YT Music work for custom selected app icons ([4b9e566](https://github.com/anddea/revanced-patches/commit/4b9e566f28592db21ca72ca35874ad8967ab1ca8))
* **YouTube & YouTube Music - Custom branding:** Support dynamic optional files in user-provided custom icon folders ([8f11517](https://github.com/anddea/revanced-patches/commit/8f115174d89d59f5cd45284a1b390c6e5cdfa470))
* **YouTube & YouTube Music - Spoof video streams:** Make `TV Simply` available in signed-out or incognito mode by generating a PoToken ([d1a2959](https://github.com/anddea/revanced-patches/commit/d1a295995057daf0c703f92a3e50f51531346c8c))
* **YouTube & YouTube Music - Theme:** Add `Splash animation size` setting ([a75e79f](https://github.com/anddea/revanced-patches/commit/a75e79f7604f4fb9181575cc4a0bc0c78fdd761e))
* **YouTube & YouTube Music:** Remove `Material You` patch, merge it with `Theme` patch ([a8eb12c](https://github.com/anddea/revanced-patches/commit/a8eb12cf27b073aed3a5d688a386aefd1c34bbd0))
* **YouTube Music - Flyout menu components:** Add `Override Download menu` setting ([deb3fdc](https://github.com/anddea/revanced-patches/commit/deb3fdc761dbbd2404c3205a224108759b92faa7))
* **YouTube Music - Player components:** Add `Change navigation bar color` setting ([fdac1be](https://github.com/anddea/revanced-patches/commit/fdac1be57105b525cacea2f2cdc263101e9b367f))
* **YouTube:** Add `Fullscreen video scale` patch ([9e91f8e](https://github.com/anddea/revanced-patches/commit/9e91f8e422ff146ff2d9aba1152000f1a7b78d4e))
* **YouTube:** Add `Gemini` patch and `Search settings with Gemini` setting ([6fcbc7b](https://github.com/anddea/revanced-patches/commit/6fcbc7bcd3768804416b439d23520c226c3d5e8a))

# [4.3.0-dev.2](https://github.com/anddea/revanced-patches/compare/v4.3.0-dev.1...v4.3.0-dev.2) (2026-08-21)


### Bug Fixes

* **YouTube Music:** Multiline settings did not act like multiline ([e3f27fb](https://github.com/anddea/revanced-patches/commit/e3f27fb020b4039252100aeac4f78d2aa39da597))


### Features

* **YouTube - Navigation bar components:** Use a different method to `Disable translucent status bar` ([e5566e0](https://github.com/anddea/revanced-patches/commit/e5566e0e1abfc409184b16229d7cb35255a197f2))
* **YouTube - Remove background playback restrictions:** Prevent paused videos from auto-resuming after returning to app ([e5a5858](https://github.com/anddea/revanced-patches/commit/e5a5858f4c7c61a66f468601029d45d25f5df95f))
* **YouTube - Video playback:** Add `Default playback audio pitch` setting ([8db1c08](https://github.com/anddea/revanced-patches/commit/8db1c081fcd680157ea81ca8e1e75558a159db44))
* **YouTube & YouTube Music - Theme:** Add in-app settings for `Theme` patch ([20817e7](https://github.com/anddea/revanced-patches/commit/20817e7544e08dc0db1b2d3812bde7e9e11cb9cf))
* **YouTube & YouTube Music:** Replace old `Custom branding name`, `Custom branding icon`, and `Custom header` patches with `Custom branding` with in-app settings ([289be0b](https://github.com/anddea/revanced-patches/commit/289be0b8bead600d4182c1e7132cf05f6daf7e9e))
* **YouTube Music - Spoof app version:** Prolong the life of the `v6.20+` app versions for just a little while longer ([4459eb1](https://github.com/anddea/revanced-patches/commit/4459eb193e95e13d420b7be05670098d7d0f97b6))
* **YouTube:** Add "Enable tablet layout in player" setting ([395dea3](https://github.com/anddea/revanced-patches/commit/395dea319d4bb82e29bd455dd671cac91bd129f6))
* **YouTube:** Add `Back press in feed` setting ([f77c687](https://github.com/anddea/revanced-patches/commit/f77c6872ba9174f12e91b16f5d2a0dbc72bec1a6))
* **YouTube:** Enable `Theme` patch by default ([3115dfd](https://github.com/anddea/revanced-patches/commit/3115dfdd029866399ba93f6c93fdd07cddb1150e))

# [4.3.0-dev.1](https://github.com/anddea/revanced-patches/compare/v4.2.0...v4.3.0-dev.1) (2026-08-13)


### Bug Fixes

* **YouTube - Shorts components:** Fix custom actions issues for server-side rendered flyout menu ([aa99f45](https://github.com/anddea/revanced-patches/commit/aa99f45fdd2de58cbf137e6debb7ab3a959f1974))


### Features

* **YouTube - Navigation bar components:** Add `Navigation bar order` and `Show Search` settings ([61452b4](https://github.com/anddea/revanced-patches/commit/61452b4323382e9e5ccd4bc2e3542b191fe8b442))
* **YouTube - Shorts components:** Add `Hide Save button` setting ([78470f2](https://github.com/anddea/revanced-patches/commit/78470f24aa5fdfaf6dc38722a1d6edc120aeb0c4))
* **YouTube - Swipe controls:** Add separate `Horizontal swipe area` and `Vertical swipe area` settings ([b7215c7](https://github.com/anddea/revanced-patches/commit/b7215c7a9215b31e0259e4900ee8ea7b7f81d009))
* **YouTube - Theme:** Replace `Disable splash animation` with `Splash screen style` ([40b184d](https://github.com/anddea/revanced-patches/commit/40b184de0a3326ac8cff252a80374944a6b82fba))
* **YouTube - Toolbar components:** Add `Add to queue and open queue` button in WebView channel search results ([12a2ab4](https://github.com/anddea/revanced-patches/commit/12a2ab476cbde6c9fbaebad1e2fb5c4f710e1662))
* **YouTube & YouTube Music:** Add sliders to settings, add `Show summaries for slider settings` setting ([58e6508](https://github.com/anddea/revanced-patches/commit/58e65084a0f5b100d9c5a116670d9a0423ebdbad))
* **YouTube:** Replace `Hook YouTube Music actions` with `Override YouTube Music buttons` patch ([2dd90e2](https://github.com/anddea/revanced-patches/commit/2dd90e2dfeb14f50ea5ebb2b158fca29e225c1fa))

# [4.2.0](https://github.com/anddea/revanced-patches/compare/v4.1.0...v4.2.0) (2026-08-07)


### Bug Fixes

* **YouTube - Hide ads:** Add missing filters ([d69d820](https://github.com/anddea/revanced-patches/commit/d69d8207f573146693038ab5d3ef023df658df41))
* **YouTube - Hook download actions:** Prevent crash on hooking playlist download button ([9da5fa4](https://github.com/anddea/revanced-patches/commit/9da5fa4b37bd25237a25f0a60884be1444acebeb))
* **YouTube - Seekbar components:** Fix a few issues with seekbar thumbnails ([0a9b2b5](https://github.com/anddea/revanced-patches/commit/0a9b2b5f3b48a30aa0cc1d5da2753c8896221341))
* **YouTube - Settings:** The app language briefly changed when RVX language was updated ([c69adfd](https://github.com/anddea/revanced-patches/commit/c69adfdf11168babdb46897ea9c3e99142dbf030))
* **YouTube - SponsorBlock:** Segments skipped only once when `Skip automatically` was selected ([1267fb8](https://github.com/anddea/revanced-patches/commit/1267fb88aae2b57de4696a3b640104967ba23268))
* **YouTube - Wide search bar:** Fix missing wide search bar in `You` tab for `v20.51` ([2fbde74](https://github.com/anddea/revanced-patches/commit/2fbde74e24304bb954d9aba6c0d7b7cba2b0243b))
* **YouTube & YouTube Music - Return YouTube Username:** Did not work for some versions ([b60e5c8](https://github.com/anddea/revanced-patches/commit/b60e5c86ae3a9972b685d72aac85ce1d3ca629bb))
* **YouTube & YT Music:** Remove required fields for some patch option types ([a54b9b6](https://github.com/anddea/revanced-patches/commit/a54b9b67f5c66148162896e7e0c8cdc2cc74b4ff))
* **YouTube Music - Disable music video in album:** Did not apply to `v9.15` ([75462be](https://github.com/anddea/revanced-patches/commit/75462be72eb55c1e58b4772c08de6b23766ca824))
* **YouTube Music - Flyout menu:** Like button was visible in flyout menu for `v9.15` after hiding ([98e5500](https://github.com/anddea/revanced-patches/commit/98e5500b5d1f6137ea50788f299a97c17bf45a5c))
* **YouTube Music - Hide action bar components:** Action bar buttons disappeared with specific settings ([885aa9a](https://github.com/anddea/revanced-patches/commit/885aa9adb75ab97eef9ef8ffe3908662d3e7df02))
* **YouTube Music - Navigation bar components:** `Replace Samples button` and `Replace Upgrade button` did not apply to `v9.15` ([f1920c8](https://github.com/anddea/revanced-patches/commit/f1920c8581de94f5845898eb830464f9d8c00462))
* **YouTube Music - Player components:** `Change player background color` did not apply to `v9.15` ([bc526f4](https://github.com/anddea/revanced-patches/commit/bc526f4d774fadf5347ee44da02a0efb5abd93ed))
* **YouTube Music - Player components:** `Enable thick seekbar` did not work for `v9.15` ([36c85ad](https://github.com/anddea/revanced-patches/commit/36c85ad139b0e12f9a5ca817ae096ad9cf210df3))
* **YouTube Music - Player components:** Swipe to dismiss miniplayer not working ([2dfb34e](https://github.com/anddea/revanced-patches/commit/2dfb34e4d48e9bc4bf27d7e8423f9ae7adc62b1d))
* **YouTube Music - SponsorBlock:** Action dialog attached to parent activity ([ff7fa97](https://github.com/anddea/revanced-patches/commit/ff7fa978ea136c16400409488738e74caef10ede))


### Features

* **YouTube - Gemini:** Break long transcription sentences into smaller chunks for better subtitle experience ([dc87d8b](https://github.com/anddea/revanced-patches/commit/dc87d8b8612be02b1c2a5f6e48ef2c3707f2c572))
* **YouTube - Hide action buttons:** Hide new action buttons ([9fe72eb](https://github.com/anddea/revanced-patches/commit/9fe72eb235c2aa1a685c9b7f93fe5612542a6967))
* **YouTube - Hide actions buttons:** Add `Restore old video action bar` setting (`v20.21+`) ([aff0856](https://github.com/anddea/revanced-patches/commit/aff085608c3f50686351d1fc2db1dbbd2da864e8))
* **YouTube - Hide feed components:** Add "Hide 'Invite others to message' card" setting ([0cd9f3d](https://github.com/anddea/revanced-patches/commit/0cd9f3dc088ccf33e53773dd1aa5dc19edb1a190))
* **YouTube - Hide layout components:** Add `Explore menu` filter settings ([09b1ad9](https://github.com/anddea/revanced-patches/commit/09b1ad90cd95fb5073eaab5d9d8af15508eeebcc))
* **YouTube - Hook download actions:** Add `Override Play next in queue` setting (`v20.21+`) ([8f4674c](https://github.com/anddea/revanced-patches/commit/8f4674c705a773965d8ef06b6e0eaf03a2472e87))
* **YouTube - Hook download actions:** Add `Override Play next in queue` setting (for all supported versions), and remove right-side badge ([187c4b3](https://github.com/anddea/revanced-patches/commit/187c4b396d73683a4a30c4e8c4564a874d27b566))
* **YouTube - Miniplayer:** Add `Disable playback with horizontal drag` and `Disable automatic reposition` settings ([7471cf9](https://github.com/anddea/revanced-patches/commit/7471cf9e77d76f2311265ed12a92d848157c6fe3))
* **YouTube - Navigation bar components:** Add `Enable navigation bar animations`, and `Show Settings` settings (`v20.21+`) ([90cae4a](https://github.com/anddea/revanced-patches/commit/90cae4afdf7a006ce2ea1d549590cf0eb9f3bd51))
* **YouTube - Overlay buttons:** Add loop segment button ([bef4820](https://github.com/anddea/revanced-patches/commit/bef4820e98ee6d275e29daa769c12a73e555051f))
* **YouTube - Overlay buttons:** Make overlay buttons scrollable, add `Max buttons in landscape` and `Max buttons in portrait` settings ([5d46119](https://github.com/anddea/revanced-patches/commit/5d46119e2865e59c33e8f5f0937571bd7e694f3e))
* **YouTube - Return YouTube Dislike:** Add like and dislike count to new layout action buttons ([e69522c](https://github.com/anddea/revanced-patches/commit/e69522c48fadfda51d870e01b3f91144de1fc809))
* **YouTube - Seekbar components:** Add "Enable seekbar thumbnails" setting ([75d8969](https://github.com/anddea/revanced-patches/commit/75d8969cec5338521bc7a05dee9a8078282d6ce7))
* **YouTube - Toolbar components:** Add `Show Settings in toolbar` setting ([fcf93bf](https://github.com/anddea/revanced-patches/commit/fcf93bf025ebfaa582206a1c5b9a3c6c1ca37854))
* **YouTube - Wide search bar:** Add support for newer versions ([426f2f4](https://github.com/anddea/revanced-patches/commit/426f2f499a1723a8d7cca12dc1e8445c99b7b098))
* **YouTube & YouTube Music - Spoof video streams:** Default client maintenance ([7aa53cb](https://github.com/anddea/revanced-patches/commit/7aa53cbbdd5139a63647d2e50979b00cfb8bf4e9))
* **YouTube & YouTube Music:** Add `Settings menu filter` patch, replace old settings ([7075602](https://github.com/anddea/revanced-patches/commit/70756028d32467a36cbea0bc82a73aff8755e8df))
* **YouTube & YouTube Music:** Rename `Disable forced auto audio tracks` to `Force original audio` ([299bbaf](https://github.com/anddea/revanced-patches/commit/299bbaf90e4721241208f502164426242446f883))
* **YouTube Music - Flyout menu components:** Add bold `Playback speed` & `Watch on YouTube` icons ([#1648](https://github.com/anddea/revanced-patches/issues/1648)) ([519f86a](https://github.com/anddea/revanced-patches/commit/519f86ac741f0a77ffc99bca16f4941c7d4daff3))
* **YouTube Music - Hide action bar components:** Add `Hide Details button` and `Hide Live chat replay button` settings ([6a5873e](https://github.com/anddea/revanced-patches/commit/6a5873efcbf0db5cb69a5aaccca28cf5731ef03f))
* **YouTube Music:** Add `Third-party lyrics` patch (`v9.15`) ([972ff06](https://github.com/anddea/revanced-patches/commit/972ff0606ede43fd47fa62427b81a6ed293d5998))
* **YouTube Music:** Add `Track crossfade` patch (`v9.15`) ([3474ed5](https://github.com/anddea/revanced-patches/commit/3474ed554a9fa103d4dd030aacbb139efa501f84))
* **YouTube:** Add `Custom DPI` patch ([ba3bdc8](https://github.com/anddea/revanced-patches/commit/ba3bdc84864d1182dc9dc5a09b6848996109e397))
* **YouTube:** Add `Playback in feeds` patch ([e7c191d](https://github.com/anddea/revanced-patches/commit/e7c191d03cad994993759743e6641da811a87a33))

# [4.2.0-dev.14](https://github.com/anddea/revanced-patches/compare/v4.2.0-dev.13...v4.2.0-dev.14) (2026-08-07)


### Bug Fixes

* **YouTube - Seekbar components:** Fix a few issues with seekbar thumbnails ([0a9b2b5](https://github.com/anddea/revanced-patches/commit/0a9b2b5f3b48a30aa0cc1d5da2753c8896221341))

# [4.2.0-dev.13](https://github.com/anddea/revanced-patches/compare/v4.2.0-dev.12...v4.2.0-dev.13) (2026-08-07)


### Bug Fixes

* **YouTube Music - Flyout menu:** Like button was visible in flyout menu for `v9.15` after hiding ([98e5500](https://github.com/anddea/revanced-patches/commit/98e5500b5d1f6137ea50788f299a97c17bf45a5c))


### Features

* **YouTube & YouTube Music:** Rename `Disable forced auto audio tracks` to `Force original audio` ([299bbaf](https://github.com/anddea/revanced-patches/commit/299bbaf90e4721241208f502164426242446f883))

# [4.2.0-dev.12](https://github.com/anddea/revanced-patches/compare/v4.2.0-dev.11...v4.2.0-dev.12) (2026-08-06)


### Bug Fixes

* **YouTube - Settings:** The app language briefly changed when RVX language was updated ([c69adfd](https://github.com/anddea/revanced-patches/commit/c69adfdf11168babdb46897ea9c3e99142dbf030))
* **YouTube - SponsorBlock:** Segments skipped only once when `Skip automatically` was selected ([1267fb8](https://github.com/anddea/revanced-patches/commit/1267fb88aae2b57de4696a3b640104967ba23268))
* **YouTube - Wide search bar:** Fix missing wide search bar in `You` tab for `v20.51` ([2fbde74](https://github.com/anddea/revanced-patches/commit/2fbde74e24304bb954d9aba6c0d7b7cba2b0243b))
* **YouTube Music - Player components:** `Enable thick seekbar` did not work for `v9.15` ([36c85ad](https://github.com/anddea/revanced-patches/commit/36c85ad139b0e12f9a5ca817ae096ad9cf210df3))


### Features

* **YouTube - Gemini:** Break long transcription sentences into smaller chunks for better subtitle experience ([dc87d8b](https://github.com/anddea/revanced-patches/commit/dc87d8b8612be02b1c2a5f6e48ef2c3707f2c572))
* **YouTube - Hide feed components:** Add "Hide 'Invite others to message' card" setting ([0cd9f3d](https://github.com/anddea/revanced-patches/commit/0cd9f3dc088ccf33e53773dd1aa5dc19edb1a190))
* **YouTube - Hide layout components:** Add `Explore menu` filter settings ([09b1ad9](https://github.com/anddea/revanced-patches/commit/09b1ad90cd95fb5073eaab5d9d8af15508eeebcc))
* **YouTube Music:** Add `Third-party lyrics` patch (`v9.15`) ([972ff06](https://github.com/anddea/revanced-patches/commit/972ff0606ede43fd47fa62427b81a6ed293d5998))
* **YouTube:** Add `Custom DPI` patch ([ba3bdc8](https://github.com/anddea/revanced-patches/commit/ba3bdc84864d1182dc9dc5a09b6848996109e397))
* **YouTube:** Add `Playback in feeds` patch ([e7c191d](https://github.com/anddea/revanced-patches/commit/e7c191d03cad994993759743e6641da811a87a33))

# [4.2.0-dev.11](https://github.com/anddea/revanced-patches/compare/v4.2.0-dev.10...v4.2.0-dev.11) (2026-08-03)


### Bug Fixes

* **YouTube - Hide ads:** Add missing filters ([d69d820](https://github.com/anddea/revanced-patches/commit/d69d8207f573146693038ab5d3ef023df658df41))

# [4.2.0-dev.10](https://github.com/anddea/revanced-patches/compare/v4.2.0-dev.9...v4.2.0-dev.10) (2026-08-03)


### Bug Fixes

* **YouTube & YT Music:** Remove required fields for some patch option types ([a54b9b6](https://github.com/anddea/revanced-patches/commit/a54b9b67f5c66148162896e7e0c8cdc2cc74b4ff))

# [4.2.0-dev.9](https://github.com/anddea/revanced-patches/compare/v4.2.0-dev.8...v4.2.0-dev.9) (2026-07-31)


### Features

* **YouTube - Seekbar components:** Add "Enable seekbar thumbnails" setting ([75d8969](https://github.com/anddea/revanced-patches/commit/75d8969cec5338521bc7a05dee9a8078282d6ce7))
* **YouTube - Wide search bar:** Add support for newer versions ([426f2f4](https://github.com/anddea/revanced-patches/commit/426f2f499a1723a8d7cca12dc1e8445c99b7b098))
* **YouTube Music - Flyout menu components:** Add bold `Playback speed` & `Watch on YouTube` icons ([#1648](https://github.com/anddea/revanced-patches/issues/1648)) ([519f86a](https://github.com/anddea/revanced-patches/commit/519f86ac741f0a77ffc99bca16f4941c7d4daff3))

# [4.2.0-dev.8](https://github.com/anddea/revanced-patches/compare/v4.2.0-dev.7...v4.2.0-dev.8) (2026-07-24)


### Bug Fixes

* **YouTube & YouTube Music - Return YouTube Username:** Did not work for some versions ([b60e5c8](https://github.com/anddea/revanced-patches/commit/b60e5c86ae3a9972b685d72aac85ce1d3ca629bb))


### Features

* **YouTube & YouTube Music - Spoof video streams:** Default client maintenance ([7aa53cb](https://github.com/anddea/revanced-patches/commit/7aa53cbbdd5139a63647d2e50979b00cfb8bf4e9))
* **YouTube & YouTube Music:** Add `Settings menu filter` patch, replace old settings ([7075602](https://github.com/anddea/revanced-patches/commit/70756028d32467a36cbea0bc82a73aff8755e8df))

# [4.2.0-dev.7](https://github.com/anddea/revanced-patches/compare/v4.2.0-dev.6...v4.2.0-dev.7) (2026-07-16)


### Bug Fixes

* **YouTube Music - Navigation bar components:** `Replace Samples button` and `Replace Upgrade button` did not apply to `v9.15` ([f1920c8](https://github.com/anddea/revanced-patches/commit/f1920c8581de94f5845898eb830464f9d8c00462))

# [4.2.0-dev.6](https://github.com/anddea/revanced-patches/compare/v4.2.0-dev.5...v4.2.0-dev.6) (2026-07-15)


### Bug Fixes

* **YouTube Music - Disable music video in album:** Did not apply to `v9.15` ([75462be](https://github.com/anddea/revanced-patches/commit/75462be72eb55c1e58b4772c08de6b23766ca824))
* **YouTube Music - Player components:** `Change player background color` did not apply to `v9.15` ([bc526f4](https://github.com/anddea/revanced-patches/commit/bc526f4d774fadf5347ee44da02a0efb5abd93ed))

# [4.2.0-dev.5](https://github.com/anddea/revanced-patches/compare/v4.2.0-dev.4...v4.2.0-dev.5) (2026-07-14)


### Bug Fixes

* **YouTube Music - SponsorBlock:** Action dialog attached to parent activity ([ff7fa97](https://github.com/anddea/revanced-patches/commit/ff7fa978ea136c16400409488738e74caef10ede))


### Features

* **YouTube Music - Hide action bar components:** Add `Hide Details button` and `Hide Live chat replay button` settings ([6a5873e](https://github.com/anddea/revanced-patches/commit/6a5873efcbf0db5cb69a5aaccca28cf5731ef03f))

# [4.2.0-dev.4](https://github.com/anddea/revanced-patches/compare/v4.2.0-dev.3...v4.2.0-dev.4) (2026-07-10)


### Bug Fixes

* **YouTube - Hook download actions:** Prevent crash on hooking playlist download button ([9da5fa4](https://github.com/anddea/revanced-patches/commit/9da5fa4b37bd25237a25f0a60884be1444acebeb))

# [4.2.0-dev.3](https://github.com/anddea/revanced-patches/compare/v4.2.0-dev.2...v4.2.0-dev.3) (2026-07-10)


### Bug Fixes

* **YouTube Music - Player components:** Swipe to dismiss miniplayer not working ([2dfb34e](https://github.com/anddea/revanced-patches/commit/2dfb34e4d48e9bc4bf27d7e8423f9ae7adc62b1d))


### Features

* **YouTube - Hook download actions:** Add `Override Play next in queue` setting (for all supported versions), and remove right-side badge ([187c4b3](https://github.com/anddea/revanced-patches/commit/187c4b396d73683a4a30c4e8c4564a874d27b566))
* **YouTube - Miniplayer:** Add `Disable playback with horizontal drag` and `Disable automatic reposition` settings ([7471cf9](https://github.com/anddea/revanced-patches/commit/7471cf9e77d76f2311265ed12a92d848157c6fe3))

# [4.2.0-dev.2](https://github.com/anddea/revanced-patches/compare/v4.2.0-dev.1...v4.2.0-dev.2) (2026-07-03)


### Bug Fixes

* **YouTube Music - Hide action bar components:** Action bar buttons disappeared with specific settings ([885aa9a](https://github.com/anddea/revanced-patches/commit/885aa9adb75ab97eef9ef8ffe3908662d3e7df02))


### Features

* **YouTube - Hook download actions:** Add `Override Play next in queue` setting (`v20.21+`) ([8f4674c](https://github.com/anddea/revanced-patches/commit/8f4674c705a773965d8ef06b6e0eaf03a2472e87))
* **YouTube - Toolbar components:** Add `Show Settings in toolbar` setting ([fcf93bf](https://github.com/anddea/revanced-patches/commit/fcf93bf025ebfaa582206a1c5b9a3c6c1ca37854))
* **YouTube Music:** Add `Track crossfade` patch (`v9.15`) ([3474ed5](https://github.com/anddea/revanced-patches/commit/3474ed554a9fa103d4dd030aacbb139efa501f84))

# [4.2.0-dev.1](https://github.com/anddea/revanced-patches/compare/v4.1.0...v4.2.0-dev.1) (2026-06-26)


### Features

* **YouTube - Hide action buttons:** Hide new action buttons ([9fe72eb](https://github.com/anddea/revanced-patches/commit/9fe72eb235c2aa1a685c9b7f93fe5612542a6967))
* **YouTube - Hide actions buttons:** Add `Restore old video action bar` setting (`v20.21+`) ([aff0856](https://github.com/anddea/revanced-patches/commit/aff085608c3f50686351d1fc2db1dbbd2da864e8))
* **YouTube - Navigation bar components:** Add `Enable navigation bar animations`, and `Show Settings` settings (`v20.21+`) ([90cae4a](https://github.com/anddea/revanced-patches/commit/90cae4afdf7a006ce2ea1d549590cf0eb9f3bd51))
* **YouTube - Overlay buttons:** Add loop segment button ([bef4820](https://github.com/anddea/revanced-patches/commit/bef4820e98ee6d275e29daa769c12a73e555051f))
* **YouTube - Overlay buttons:** Make overlay buttons scrollable, add `Max buttons in landscape` and `Max buttons in portrait` settings ([5d46119](https://github.com/anddea/revanced-patches/commit/5d46119e2865e59c33e8f5f0937571bd7e694f3e))
* **YouTube - Return YouTube Dislike:** Add like and dislike count to new layout action buttons ([e69522c](https://github.com/anddea/revanced-patches/commit/e69522c48fadfda51d870e01b3f91144de1fc809))

# [4.1.0](https://github.com/anddea/revanced-patches/compare/v4.0.0...v4.1.0) (2026-06-16)


### Bug Fixes

* **YouTube - Change share sheet:** System share sheet did not work previously ([cfd5406](https://github.com/anddea/revanced-patches/commit/cfd5406bb33bc765bf8027b3cca4f99050230491))
* **YouTube - Disable resuming Shorts on startup:** Failed on `v20.05.46` ([dcf233e](https://github.com/anddea/revanced-patches/commit/dcf233e2961c6b43e21f721948a7d5b5512c1419))
* **YouTube - Flyout menu components:** Quality menu was always hidden ([f92e67e](https://github.com/anddea/revanced-patches/commit/f92e67e5325a86d872d539155229c8ae64a0ec7e))
* **YouTube - Settings:** Crashed upon launch in some cases ([42f97f3](https://github.com/anddea/revanced-patches/commit/42f97f336aba8e3888d34faf8640ab950f8d5f94))
* **YouTube - Shorts components:** Action buttons were missing in older versions ([4d0d982](https://github.com/anddea/revanced-patches/commit/4d0d9824945d9ff8798427bbff1df32910896dda))
* **YouTube - Shorts components:** Quality menu had a background blackbox visual bug ([d07e875](https://github.com/anddea/revanced-patches/commit/d07e875f8f42481d621f547ebd4dd3b6b4bc358c))
* **YouTube - Toolbar components:** Channel search rendered a blank screen for specific locales ([62d624d](https://github.com/anddea/revanced-patches/commit/62d624d5caf34b2d3b389aceb117159d6d7ac333))
* **YouTube - Toolbar components:** Channel search rendered blank screen under specific network conditions ([34f74b0](https://github.com/anddea/revanced-patches/commit/34f74b09b72f6b604c1dc3224e1e5f483c048080))
* **YouTube - Video playback:** Speed was capped at 2x for `v20.34+` ([3cb6a25](https://github.com/anddea/revanced-patches/commit/3cb6a25b2b43eed5c4aae8f054f32e5a0cdaa814))
* **YouTube - Visual preferences icons:** Custom branding icons scaling issues fixed ([376fd4e](https://github.com/anddea/revanced-patches/commit/376fd4e929441a4ce0133dc8ecbe431db8f48639))
* **YouTube - Voice Over Translation:** Requesting audio translation did not work ([7fe8ff3](https://github.com/anddea/revanced-patches/commit/7fe8ff3585f3e0d3dc91e63b192cdbe4a520d10e))
* **YouTube Music - Settings:** Import/Export settings did not work ([46e0b15](https://github.com/anddea/revanced-patches/commit/46e0b1592ec09e489bb2ee9d6560e60f04a10f92))
* **YouTube Music:** `v6.2x.xx` failed to patch ([541263e](https://github.com/anddea/revanced-patches/commit/541263e74d6b8be88e6dd1007feb80c6077dbd77))


### Features

* **Reddit:** Drop support, migrated to and updated in [Morphe](https://github.com/MorpheApp/morphe-patches/) ([be90cb1](https://github.com/anddea/revanced-patches/commit/be90cb16cbd17e452a944283c24e26afb9b17efd))
* **YouTube - Hide comments components:** Add `Enable comments carousel filter` setting ([5f857aa](https://github.com/anddea/revanced-patches/commit/5f857aa9bb393f75517a9c5fb073eafb982b9c22))
* **YouTube - Hide layout components:** Add `Hide 'Sync to video' button` setting ([9ed1bf6](https://github.com/anddea/revanced-patches/commit/9ed1bf62425731016485b34e566338ddc2dc00e0))
* **YouTube - Navigation bar components:** Add `Disable auto-hiding navigation bar` setting ([812ca4b](https://github.com/anddea/revanced-patches/commit/812ca4b2c1781618aa77d9317b2a733ee6373b27))
* **YouTube - Settings:** Add `Disable bold icons` setting ([52e022c](https://github.com/anddea/revanced-patches/commit/52e022c36b75f9d0ea0e8bea23fab844f6c66d75))
* **YouTube - Shorts components:** Add Yandex VOT to custom flyout actions, fix custom actions flyout menu ([84e91ed](https://github.com/anddea/revanced-patches/commit/84e91edb3d6afb3cbb058cb9dd56e375ac2bd62c))
* **YouTube - SponsorBlock:** Add submit `Highlight` segments and fix saved time calculation ([a48c18e](https://github.com/anddea/revanced-patches/commit/a48c18eafca6b5bf41b1f009108d85eff005adc9))
* **YouTube - Toolbar components:** Add `Hide search bar back button` setting ([fb378b1](https://github.com/anddea/revanced-patches/commit/fb378b15f07761a5390c4f5dd379f67ae841d84d))
* **YouTube - Toolbar components:** Add channel search ([970fb5b](https://github.com/anddea/revanced-patches/commit/970fb5b22b8f025477c33e2b53a20efc1fb0a377))
* **YouTube - Voice Over Translation:** Add authorization support for requesting live voice translation ([#1555](https://github.com/anddea/revanced-patches/issues/1555)) ([1999294](https://github.com/anddea/revanced-patches/commit/19992946b872a3a9c8bb61506f576c8653c89cdd))
* **YouTube - Voice Over Translation:** Automatically retrieve latest VOT host ([71c8919](https://github.com/anddea/revanced-patches/commit/71c8919b74e86efaff3b7676399ceeb2a009e8b9))
* **YouTube Music - Settings:** Add search to preferences ([b0fa388](https://github.com/anddea/revanced-patches/commit/b0fa388b0c67f298c7c603a21ad211bf20e3c6b6))
* **YouTube:** Add support for `v20.51.39` ([cb37d72](https://github.com/anddea/revanced-patches/commit/cb37d72a434d96daabccb7d3ebdac324b50d2777))

# [4.1.0-dev.9](https://github.com/anddea/revanced-patches/compare/v4.1.0-dev.8...v4.1.0-dev.9) (2026-06-15)


### Bug Fixes

* **YouTube - Toolbar components:** Channel search rendered a blank screen for specific locales ([62d624d](https://github.com/anddea/revanced-patches/commit/62d624d5caf34b2d3b389aceb117159d6d7ac333))

# [4.1.0-dev.8](https://github.com/anddea/revanced-patches/compare/v4.1.0-dev.7...v4.1.0-dev.8) (2026-06-12)


### Bug Fixes

* **YouTube - Toolbar components:** Channel search rendered blank screen under specific network conditions ([34f74b0](https://github.com/anddea/revanced-patches/commit/34f74b09b72f6b604c1dc3224e1e5f483c048080))


### Features

* **YouTube - Toolbar components:** Add `Hide search bar back button` setting ([fb378b1](https://github.com/anddea/revanced-patches/commit/fb378b15f07761a5390c4f5dd379f67ae841d84d))

# [4.1.0-dev.7](https://github.com/anddea/revanced-patches/compare/v4.1.0-dev.6...v4.1.0-dev.7) (2026-06-11)


### Bug Fixes

* **YouTube - Shorts components:** Action buttons were missing in older versions ([4d0d982](https://github.com/anddea/revanced-patches/commit/4d0d9824945d9ff8798427bbff1df32910896dda))


### Features

* **YouTube - Hide layout components:** Add `Hide 'Sync to video' button` setting ([9ed1bf6](https://github.com/anddea/revanced-patches/commit/9ed1bf62425731016485b34e566338ddc2dc00e0))
* **YouTube - Toolbar components:** Add channel search ([970fb5b](https://github.com/anddea/revanced-patches/commit/970fb5b22b8f025477c33e2b53a20efc1fb0a377))

# [4.1.0-dev.6](https://github.com/anddea/revanced-patches/compare/v4.1.0-dev.5...v4.1.0-dev.6) (2026-06-10)


### Features

* **YouTube - Voice Over Translation:** Add authorization support for requesting live voice translation ([#1555](https://github.com/anddea/revanced-patches/issues/1555)) ([1999294](https://github.com/anddea/revanced-patches/commit/19992946b872a3a9c8bb61506f576c8653c89cdd))

# [4.1.0-dev.5](https://github.com/anddea/revanced-patches/compare/v4.1.0-dev.4...v4.1.0-dev.5) (2026-06-06)


### Bug Fixes

* **YouTube - Shorts components:** Quality menu had a background blackbox visual bug ([d07e875](https://github.com/anddea/revanced-patches/commit/d07e875f8f42481d621f547ebd4dd3b6b4bc358c))
* **YouTube - Visual preferences icons:** Custom branding icons scaling issues fixed ([376fd4e](https://github.com/anddea/revanced-patches/commit/376fd4e929441a4ce0133dc8ecbe431db8f48639))


### Features

* **YouTube - Settings:** Add `Disable bold icons` setting ([52e022c](https://github.com/anddea/revanced-patches/commit/52e022c36b75f9d0ea0e8bea23fab844f6c66d75))

# [4.1.0-dev.4](https://github.com/anddea/revanced-patches/compare/v4.1.0-dev.3...v4.1.0-dev.4) (2026-06-04)


### Bug Fixes

* **YouTube - Flyout menu components:** Quality menu was always hidden ([f92e67e](https://github.com/anddea/revanced-patches/commit/f92e67e5325a86d872d539155229c8ae64a0ec7e))
* **YouTube - Settings:** Crashed upon launch in some cases ([42f97f3](https://github.com/anddea/revanced-patches/commit/42f97f336aba8e3888d34faf8640ab950f8d5f94))


### Features

* **YouTube - Shorts components:** Add Yandex VOT to custom flyout actions, fix custom actions flyout menu ([84e91ed](https://github.com/anddea/revanced-patches/commit/84e91edb3d6afb3cbb058cb9dd56e375ac2bd62c))

# [4.1.0-dev.3](https://github.com/anddea/revanced-patches/compare/v4.1.0-dev.2...v4.1.0-dev.3) (2026-06-01)


### Bug Fixes

* **YouTube - Disable resuming Shorts on startup:** Failed on `v20.05.46` ([dcf233e](https://github.com/anddea/revanced-patches/commit/dcf233e2961c6b43e21f721948a7d5b5512c1419))
* **YouTube - Video playback:** Speed was capped at 2x for `v20.34+` ([3cb6a25](https://github.com/anddea/revanced-patches/commit/3cb6a25b2b43eed5c4aae8f054f32e5a0cdaa814))
* **YouTube Music - Settings:** Import/Export settings did not work ([46e0b15](https://github.com/anddea/revanced-patches/commit/46e0b1592ec09e489bb2ee9d6560e60f04a10f92))


### Features

* **YouTube - Navigation bar components:** Add `Disable auto-hiding navigation bar` setting ([812ca4b](https://github.com/anddea/revanced-patches/commit/812ca4b2c1781618aa77d9317b2a733ee6373b27))
* **YouTube - Voice Over Translation:** Automatically retrieve latest VOT host ([71c8919](https://github.com/anddea/revanced-patches/commit/71c8919b74e86efaff3b7676399ceeb2a009e8b9))

# [4.1.0-dev.2](https://github.com/anddea/revanced-patches/compare/v4.1.0-dev.1...v4.1.0-dev.2) (2026-05-29)


### Features

* **YouTube Music - Settings:** Add search to preferences ([b0fa388](https://github.com/anddea/revanced-patches/commit/b0fa388b0c67f298c7c603a21ad211bf20e3c6b6))
* **YouTube:** Add support for `v20.51.39` ([cb37d72](https://github.com/anddea/revanced-patches/commit/cb37d72a434d96daabccb7d3ebdac324b50d2777))

# [4.1.0-dev.1](https://github.com/anddea/revanced-patches/compare/v4.0.1-dev.1...v4.1.0-dev.1) (2026-05-22)


### Bug Fixes

* **YouTube - Change share sheet:** System share sheet did not work previously ([cfd5406](https://github.com/anddea/revanced-patches/commit/cfd5406bb33bc765bf8027b3cca4f99050230491))
* **YouTube - Voice Over Translation:** Requesting audio translation did not work ([7fe8ff3](https://github.com/anddea/revanced-patches/commit/7fe8ff3585f3e0d3dc91e63b192cdbe4a520d10e))


### Features

* **Reddit:** Drop support, migrated to and updated in [Morphe](https://github.com/MorpheApp/morphe-patches/) ([be90cb1](https://github.com/anddea/revanced-patches/commit/be90cb16cbd17e452a944283c24e26afb9b17efd))
* **YouTube - Hide comments components:** Add `Enable comments carousel filter` setting ([5f857aa](https://github.com/anddea/revanced-patches/commit/5f857aa9bb393f75517a9c5fb073eafb982b9c22))
* **YouTube - SponsorBlock:** Add submit `Highlight` segments and fix saved time calculation ([a48c18e](https://github.com/anddea/revanced-patches/commit/a48c18eafca6b5bf41b1f009108d85eff005adc9))

## [4.0.1-dev.1](https://github.com/anddea/revanced-patches/compare/v4.0.0...v4.0.1-dev.1) (2026-05-15)


### Bug Fixes

* **YouTube Music:** `v6.2x.xx` failed to patch ([541263e](https://github.com/anddea/revanced-patches/commit/541263e74d6b8be88e6dd1007feb80c6077dbd77))

# [4.0.0](https://github.com/anddea/revanced-patches/compare/v3.16.0...v4.0.0) (2026-03-27)


### Bug Fixes

* ARSCLib compatibility ([#1404](https://github.com/anddea/revanced-patches/issues/1404)) ([bc75d5a](https://github.com/anddea/revanced-patches/commit/bc75d5a4b05be0915beeafdda6307b014bffcce4))
* **Spoof Wi-Fi connection:** Failed previously ([7187215](https://github.com/anddea/revanced-patches/commit/718721561056a4d2ab225caad6b755c77e07328a))
* **YouTube - Custom branding name:** Custom name did not apply properly ([02b5519](https://github.com/anddea/revanced-patches/commit/02b55191134f012087684f4ef99693413d5e65b2))
* **YouTube - GmsCore:** Crashes because of the wrong intent ([829ec70](https://github.com/anddea/revanced-patches/commit/829ec708013b8a4aa66b8de59c74d0d307491e1b))
* **YouTube - Hide action buttons:** Fix empty spaces when hiding buttons ([bda1ddb](https://github.com/anddea/revanced-patches/commit/bda1ddba6959fd7d25dcb8952d986440ea7d9670))
* **YouTube - Overlay buttons:** Gemini summary could use the wrong markdown for titles ([aac78fd](https://github.com/anddea/revanced-patches/commit/aac78fdb7ce2980647f723c0f3b92f7e4e38c795))
* **YouTube - Voice Over Translation:** Do not show the VOT button if the patch is disabled ([48abec6](https://github.com/anddea/revanced-patches/commit/48abec6b41a1b878a2d24cfb2cf31fb2984c6a72))
* **YouTube & YT Music:** Fix the app crash caused by incorrect resource attribution ([5247736](https://github.com/anddea/revanced-patches/commit/5247736538743e4cec1075dce5d2ba1998816009))
* **YouTube:** Resolved patching error caused by an unexpected array value ([ca3772e](https://github.com/anddea/revanced-patches/commit/ca3772e18029b2b843f7af3b7137390cefeec6a6))


### Code Refactoring

* Migrate to Morphe patcher ([44d12f2](https://github.com/anddea/revanced-patches/commit/44d12f217ca72783c0000c09a3f77f6b0854d490))


### Features

* **YouTube - Gemini:** Redesign, support multiple API keys, add `Ask about this video` ([374b0e5](https://github.com/anddea/revanced-patches/commit/374b0e55b94c00a2a9da4d20bf58108ca71a433e))
* **YouTube - Hide ads:** Add `Hide player popup ads` setting ([06275f4](https://github.com/anddea/revanced-patches/commit/06275f4cf47c039833bf9e5e8ad8442378245a24))
* **YouTube - Overlay buttons:** Add `Gemini 3.1 Flash Lite Preview` and update prompt ([36bca64](https://github.com/anddea/revanced-patches/commit/36bca64ec6112e96d10c55f083492d30f8032e25))
* **YouTube - Overlay buttons:** Use cascade of Gemini models ([56db9b3](https://github.com/anddea/revanced-patches/commit/56db9b3195033ce39af66e8d49b09b436d4419e0))
* **YouTube - Set transcript cookies:** Add "Fix transcript" setting ([7c42e04](https://github.com/anddea/revanced-patches/commit/7c42e042387d0708991450649f8d03ae0176a278))
* **YouTube - Shorts components:** Add Open Shorts with `Regular player fullscreen` ([a5985e9](https://github.com/anddea/revanced-patches/commit/a5985e9bf5078ec7f5296a89e4c78667750e8903))
* **YouTube - Voice Over Translation:** Add Yandex voice-over translation ([#1370](https://github.com/anddea/revanced-patches/issues/1370)) ([889118e](https://github.com/anddea/revanced-patches/commit/889118eb63e2e33560347ad5c0b065d9784150f2))
* **YouTube - Voice Over Translation:** Volume patch fixes, audio proxy, immediate pause on video stop ([#1382](https://github.com/anddea/revanced-patches/issues/1382)) ([6ac278c](https://github.com/anddea/revanced-patches/commit/6ac278cc65b8e55d9f434c8b479665a00c17bedc))
* **YouTube & YT Music - Spoof video streams:** Match Morphe ([43cab65](https://github.com/anddea/revanced-patches/commit/43cab65290c3ca17c3d56a952479f1d20b83cf36))
* **YouTube, YT Music & Reddit:** Add credits ([b20f2f1](https://github.com/anddea/revanced-patches/commit/b20f2f1cb8e35ddc9cf9d7e1f8d6f84e81d462a1))
* **YouTube:** Add `Reload video` patch & reduce patches bundle size ([33fdf51](https://github.com/anddea/revanced-patches/commit/33fdf51520946ae35ba2181eaf17d6ad7c2cc44e))
* **YouTube:** Remove `Change live ring click action` patch ([bc40616](https://github.com/anddea/revanced-patches/commit/bc406169a060e9da486b67a0a3436a46154dd035))


### BREAKING CHANGES

* Patches are now migrated to Morphe patcher

Signed-off-by: Aaron Veil <70171475+anddea@users.noreply.github.com>

# [4.0.0-dev.13](https://github.com/anddea/revanced-patches/compare/v4.0.0-dev.12...v4.0.0-dev.13) (2026-03-26)


### Features

* **YouTube - Gemini:** Redesign, support multiple API keys, add `Ask about this video` ([374b0e5](https://github.com/anddea/revanced-patches/commit/374b0e55b94c00a2a9da4d20bf58108ca71a433e))

# [4.0.0-dev.12](https://github.com/anddea/revanced-patches/compare/v4.0.0-dev.11...v4.0.0-dev.12) (2026-03-25)


### Bug Fixes

* **YouTube:** Resolved patching error caused by an unexpected array value ([ca3772e](https://github.com/anddea/revanced-patches/commit/ca3772e18029b2b843f7af3b7137390cefeec6a6))

# [4.0.0-dev.11](https://github.com/anddea/revanced-patches/compare/v4.0.0-dev.10...v4.0.0-dev.11) (2026-03-25)


### Bug Fixes

* **YouTube - Custom branding name:** Custom name did not apply properly ([02b5519](https://github.com/anddea/revanced-patches/commit/02b55191134f012087684f4ef99693413d5e65b2))
* **YouTube & YT Music:** Fix the app crash caused by incorrect resource attribution ([5247736](https://github.com/anddea/revanced-patches/commit/5247736538743e4cec1075dce5d2ba1998816009))


### Features

* **YouTube - Hide ads:** Add `Hide player popup ads` setting ([06275f4](https://github.com/anddea/revanced-patches/commit/06275f4cf47c039833bf9e5e8ad8442378245a24))
* **YouTube - Set transcript cookies:** Add "Fix transcript" setting ([7c42e04](https://github.com/anddea/revanced-patches/commit/7c42e042387d0708991450649f8d03ae0176a278))
* **YouTube - Shorts components:** Add Open Shorts with `Regular player fullscreen` ([a5985e9](https://github.com/anddea/revanced-patches/commit/a5985e9bf5078ec7f5296a89e4c78667750e8903))
* **YouTube:** Remove `Change live ring click action` patch ([bc40616](https://github.com/anddea/revanced-patches/commit/bc406169a060e9da486b67a0a3436a46154dd035))

# [4.0.0-dev.10](https://github.com/anddea/revanced-patches/compare/v4.0.0-dev.9...v4.0.0-dev.10) (2026-03-24)


### Features

* **YouTube:** Add `Reload video` patch & reduce patches bundle size ([33fdf51](https://github.com/anddea/revanced-patches/commit/33fdf51520946ae35ba2181eaf17d6ad7c2cc44e))

# [4.0.0-dev.9](https://github.com/anddea/revanced-patches/compare/v4.0.0-dev.8...v4.0.0-dev.9) (2026-03-23)


### Bug Fixes

* **YouTube - Hide action buttons:** Fix empty spaces when hiding buttons ([bda1ddb](https://github.com/anddea/revanced-patches/commit/bda1ddba6959fd7d25dcb8952d986440ea7d9670))

# [4.0.0-dev.8](https://github.com/anddea/revanced-patches/compare/v4.0.0-dev.7...v4.0.0-dev.8) (2026-03-16)


### Bug Fixes

* **YouTube - Overlay buttons:** Gemini summary could use the wrong markdown for titles ([aac78fd](https://github.com/anddea/revanced-patches/commit/aac78fdb7ce2980647f723c0f3b92f7e4e38c795))


### Features

* **YouTube, YT Music & Reddit:** Add credits ([b20f2f1](https://github.com/anddea/revanced-patches/commit/b20f2f1cb8e35ddc9cf9d7e1f8d6f84e81d462a1))

# [4.0.0-dev.7](https://github.com/anddea/revanced-patches/compare/v4.0.0-dev.6...v4.0.0-dev.7) (2026-03-12)


### Features

* **YouTube - Overlay buttons:** Add `Gemini 3.1 Flash Lite Preview` and update prompt ([36bca64](https://github.com/anddea/revanced-patches/commit/36bca64ec6112e96d10c55f083492d30f8032e25))
* **YouTube & YT Music - Spoof video streams:** Match Morphe ([43cab65](https://github.com/anddea/revanced-patches/commit/43cab65290c3ca17c3d56a952479f1d20b83cf36))

# [4.0.0-dev.6](https://github.com/anddea/revanced-patches/compare/v4.0.0-dev.5...v4.0.0-dev.6) (2026-03-05)


### Bug Fixes

* ARSCLib compatibility ([#1404](https://github.com/anddea/revanced-patches/issues/1404)) ([bc75d5a](https://github.com/anddea/revanced-patches/commit/bc75d5a4b05be0915beeafdda6307b014bffcce4))


### Features

* **YouTube - Overlay buttons:** Use cascade of Gemini models ([56db9b3](https://github.com/anddea/revanced-patches/commit/56db9b3195033ce39af66e8d49b09b436d4419e0))

# [4.0.0-dev.5](https://github.com/anddea/revanced-patches/compare/v4.0.0-dev.4...v4.0.0-dev.5) (2026-02-20)


### Bug Fixes

* **YouTube - GmsCore:** Crashes because of the wrong intent ([829ec70](https://github.com/anddea/revanced-patches/commit/829ec708013b8a4aa66b8de59c74d0d307491e1b))

# [4.0.0-dev.4](https://github.com/anddea/revanced-patches/compare/v4.0.0-dev.3...v4.0.0-dev.4) (2026-02-19)


### Features

* **YouTube - Voice Over Translation:** Volume patch fixes, audio proxy, immediate pause on video stop ([#1382](https://github.com/anddea/revanced-patches/issues/1382)) ([6ac278c](https://github.com/anddea/revanced-patches/commit/6ac278cc65b8e55d9f434c8b479665a00c17bedc))

# [4.0.0-dev.3](https://github.com/anddea/revanced-patches/compare/v4.0.0-dev.2...v4.0.0-dev.3) (2026-02-15)


### Bug Fixes

* **YouTube - Voice Over Translation:** Do not show the VOT button if the patch is disabled ([48abec6](https://github.com/anddea/revanced-patches/commit/48abec6b41a1b878a2d24cfb2cf31fb2984c6a72)), closes [/github.com/anddea/revanced-patches/pull/1370#issuecomment-3901622830](https://github.com//github.com/anddea/revanced-patches/pull/1370/issues/issuecomment-3901622830)

# [4.0.0-dev.2](https://github.com/anddea/revanced-patches/compare/v4.0.0-dev.1...v4.0.0-dev.2) (2026-02-14)


### Bug Fixes

* **Spoof Wi-Fi connection:** Failed previously ([7187215](https://github.com/anddea/revanced-patches/commit/718721561056a4d2ab225caad6b755c77e07328a))

# [4.0.0-dev.1](https://github.com/anddea/revanced-patches/compare/v3.17.0-dev.1...v4.0.0-dev.1) (2026-02-13)


### Code Refactoring

* Migrate to Morphe patcher ([44d12f2](https://github.com/anddea/revanced-patches/commit/44d12f217ca72783c0000c09a3f77f6b0854d490))


### BREAKING CHANGES

* Patches are now migrated to Morphe patcher

Signed-off-by: Aaron Veil <70171475+anddea@users.noreply.github.com>

# [3.17.0-dev.1](https://github.com/anddea/revanced-patches/compare/v3.16.0...v3.17.0-dev.1) (2026-02-13)


### Features

* **YouTube - Voice Over Translation:** Add Yandex voice-over translation ([#1370](https://github.com/anddea/revanced-patches/issues/1370)) ([889118e](https://github.com/anddea/revanced-patches/commit/889118eb63e2e33560347ad5c0b065d9784150f2))

# [3.16.0](https://github.com/anddea/revanced-patches/compare/v3.15.0...v3.16.0) (2026-01-30)


### Bug Fixes

* **YouTube - Overlay buttons:** Fix issues with Gemini transcription failures and the UI layout of subtitles ([77c52ee](https://github.com/anddea/revanced-patches/commit/77c52ee38ceb9c6151f44de125b6b93b837763d1))
* **YouTube & YT Music:** Remove no longer working `Android No SDK` client from clients order ([ce23663](https://github.com/anddea/revanced-patches/commit/ce23663bf977c42accba4797576b415b6327ee96))
* **YouTube, YT Music & Reddit - Translations:** Do not add the Translations preference when the `Translations` patch is disabled ([2abf4ae](https://github.com/anddea/revanced-patches/commit/2abf4aecca9b45ce8f4486ff0b6cb0bffa850db9))


### Features

* **YouTube - Overlay buttons:** Add `Seal Plus` downloader ([98fb5d6](https://github.com/anddea/revanced-patches/commit/98fb5d63738997cd3a115c98d4bfc01971e76445))
* **YouTube - Overlay buttons:** Allow simultaneous summary and transcription operations, cache summaries and transcriptions for all videos until the app is restarted ([7325d2a](https://github.com/anddea/revanced-patches/commit/7325d2aae355fd968bea6439d9acc796f0c15e20))
* **YouTube - Overlay buttons:** Improve the translation workflow of subtitles after Yandex transcription ([88e54e6](https://github.com/anddea/revanced-patches/commit/88e54e64db3778c14a2d5cdecc6516632eae1875))
* **YouTube - Overlay buttons:** Update Gemini to `Gemini 3 Flash Preview` and fallback to `Gemini 2.5 Flash` ([16c53da](https://github.com/anddea/revanced-patches/commit/16c53dad17fdf6b1f8ae2d71d7f4825744f8ae5f))

# [3.16.0-dev.2](https://github.com/anddea/revanced-patches/compare/v3.16.0-dev.1...v3.16.0-dev.2) (2026-01-30)


### Bug Fixes

* **YouTube & YT Music:** Remove no longer working `Android No SDK` client from clients order ([ce23663](https://github.com/anddea/revanced-patches/commit/ce23663bf977c42accba4797576b415b6327ee96))

# [3.16.0-dev.1](https://github.com/anddea/revanced-patches/compare/v3.15.0...v3.16.0-dev.1) (2026-01-29)


### Bug Fixes

* **YouTube - Overlay buttons:** Fix issues with Gemini transcription failures and the UI layout of subtitles ([77c52ee](https://github.com/anddea/revanced-patches/commit/77c52ee38ceb9c6151f44de125b6b93b837763d1))
* **YouTube, YT Music & Reddit - Translations:** Do not add the Translations preference when the `Translations` patch is disabled ([2abf4ae](https://github.com/anddea/revanced-patches/commit/2abf4aecca9b45ce8f4486ff0b6cb0bffa850db9))


### Features

* **YouTube - Overlay buttons:** Add `Seal Plus` downloader ([98fb5d6](https://github.com/anddea/revanced-patches/commit/98fb5d63738997cd3a115c98d4bfc01971e76445))
* **YouTube - Overlay buttons:** Allow simultaneous summary and transcription operations, cache summaries and transcriptions for all videos until the app is restarted ([7325d2a](https://github.com/anddea/revanced-patches/commit/7325d2aae355fd968bea6439d9acc796f0c15e20))
* **YouTube - Overlay buttons:** Improve the translation workflow of subtitles after Yandex transcription ([88e54e6](https://github.com/anddea/revanced-patches/commit/88e54e64db3778c14a2d5cdecc6516632eae1875))
* **YouTube - Overlay buttons:** Update Gemini to `Gemini 3 Flash Preview` and fallback to `Gemini 2.5 Flash` ([16c53da](https://github.com/anddea/revanced-patches/commit/16c53dad17fdf6b1f8ae2d71d7f4825744f8ae5f))

# [3.15.0](https://github.com/anddea/revanced-patches/compare/v3.14.0...v3.15.0) (2026-01-01)


### Bug Fixes

* **YouTube - Swipe controls:** Validate swipe zones before intercepting for delay ([46480ca](https://github.com/anddea/revanced-patches/commit/46480cac2b119aa07108806c3ccf3bf4da7329db))
* **YouTube Music:** Fix crashes on Android 5-6 ([#1321](https://github.com/anddea/revanced-patches/issues/1321)) ([d13adb5](https://github.com/anddea/revanced-patches/commit/d13adb5401536d7d10a9d223b4d2232f37cd79d7))
* **YouTube:** External downloader was not selectable ([6752d2a](https://github.com/anddea/revanced-patches/commit/6752d2a8138a0499f5f236bccf3088314347547e))


### Features

* Align with RVX [[v5.13.1-dev.2](https://github.com/inotia00/revanced-patches/releases/tag/v5.13.1-dev.2)] ([b73819f](https://github.com/anddea/revanced-patches/commit/b73819f5d28b65c0c5f5b334decd0dd327cedf61))
* Align with RVX [[v5.13.1](https://github.com/inotia00/revanced-patches/releases/tag/v5.13.1)] ([899a8c0](https://github.com/anddea/revanced-patches/commit/899a8c0b809925ea596870f6090e277dd2ffc02f))
* Align with RVX [[v5.14.1-dev.1](https://github.com/inotia00/revanced-patches/releases/tag/v5.14.1-dev.1)] ([ab3f98c](https://github.com/anddea/revanced-patches/commit/ab3f98cb315b9b797b44ac36d7e93c0eb742aca5))
* Align with RVX [[v5.14.1-dev.2](https://github.com/inotia00/revanced-patches/releases/tag/v5.14.1-dev.2)] ([2790767](https://github.com/anddea/revanced-patches/commit/2790767543711a8e2f16c76ab5b28a874fdd1d14))
* Align with RVX [[v5.14.1-dev.3](https://github.com/inotia00/revanced-patches/releases/tag/v5.14.1-dev.3)] ([d1f40ad](https://github.com/anddea/revanced-patches/commit/d1f40ad31aedc895cb6cc316a40fdd90f66f4700))
* Align with RVX [[v5.14.1-dev.5](https://github.com/inotia00/revanced-patches/releases/tag/v5.14.1-dev.5)] ([1f4fee9](https://github.com/anddea/revanced-patches/commit/1f4fee9c4fd04e15bf3f2ee3fba13cbae6b537a2))
* Align with RVX [[v5.14.1-dev.8](https://github.com/inotia00/revanced-patches/releases/tag/v5.14.1-dev.8)] ([e97a77d](https://github.com/anddea/revanced-patches/commit/e97a77dc3bb324d08dc83d4235b44228552378cd))
* Align with RVX [[v5.14.1](https://github.com/inotia00/revanced-patches/releases/tag/v5.14.1)] ([8c04286](https://github.com/anddea/revanced-patches/commit/8c04286ec28e591399db18932c22aa6ee8b0828f))
* **Reddit:** Add `Translations` patch ([d0ab25e](https://github.com/anddea/revanced-patches/commit/d0ab25e06d917464807fc3739cdc264a2c9e67d7))
* **YouTube - Custom branding icon:** Add `Xisr Aurora`, `Xisr Evergreen` & `Xisr White` icons ([#1320](https://github.com/anddea/revanced-patches/issues/1320)) ([f945cb7](https://github.com/anddea/revanced-patches/commit/f945cb7669ab466c7194c877d5a0fe20701dfe15))
* **YouTube - Custom branding icon:** Add `Xisr Winter` icon ([#1300](https://github.com/anddea/revanced-patches/issues/1300)) ([2fb13f0](https://github.com/anddea/revanced-patches/commit/2fb13f06e8a2227025edcc5e58da9165722ecd20))
* **YouTube - Swipe controls:** Add `Speed and seek gestures delay` setting to defer horizontal swipe gestures to prevent conflict with pinch-to-zoom ([8dfd715](https://github.com/anddea/revanced-patches/commit/8dfd715a3ff596afc6242b633480167662f3ce28))
* **YouTube - Swipe controls:** Add `Swipe gestures delay` instead of `Speed and seek gestures delay` ([90dcc64](https://github.com/anddea/revanced-patches/commit/90dcc64ac5b4d5cceef6caa475e4d5c4aca0578e))

# [3.15.0-dev.9](https://github.com/anddea/revanced-patches/compare/v3.15.0-dev.8...v3.15.0-dev.9) (2025-12-31)


### Features

* Align with RVX [[v5.14.1](https://github.com/inotia00/revanced-patches/releases/tag/v5.14.1)] ([8c04286](https://github.com/anddea/revanced-patches/commit/8c04286ec28e591399db18932c22aa6ee8b0828f))

# [3.15.0-dev.8](https://github.com/anddea/revanced-patches/compare/v3.15.0-dev.7...v3.15.0-dev.8) (2025-12-28)


### Bug Fixes

* **YouTube Music:** Fix crashes on Android 5-6 ([#1321](https://github.com/anddea/revanced-patches/issues/1321)) ([d13adb5](https://github.com/anddea/revanced-patches/commit/d13adb5401536d7d10a9d223b4d2232f37cd79d7))


### Features

* Align with RVX [[v5.14.1-dev.8](https://github.com/inotia00/revanced-patches/releases/tag/v5.14.1-dev.8)] ([e97a77d](https://github.com/anddea/revanced-patches/commit/e97a77dc3bb324d08dc83d4235b44228552378cd))
* **YouTube - Custom branding icon:** Add `Xisr Aurora`, `Xisr Evergreen` & `Xisr White` icons ([#1320](https://github.com/anddea/revanced-patches/issues/1320)) ([f945cb7](https://github.com/anddea/revanced-patches/commit/f945cb7669ab466c7194c877d5a0fe20701dfe15))

# [3.15.0-dev.7](https://github.com/anddea/revanced-patches/compare/v3.15.0-dev.6...v3.15.0-dev.7) (2025-12-14)


### Features

* Align with RVX [[v5.14.1-dev.5](https://github.com/inotia00/revanced-patches/releases/tag/v5.14.1-dev.5)] ([1f4fee9](https://github.com/anddea/revanced-patches/commit/1f4fee9c4fd04e15bf3f2ee3fba13cbae6b537a2))

# [3.15.0-dev.6](https://github.com/anddea/revanced-patches/compare/v3.15.0-dev.5...v3.15.0-dev.6) (2025-12-11)


### Bug Fixes

* **YouTube - Swipe controls:** Validate swipe zones before intercepting for delay ([46480ca](https://github.com/anddea/revanced-patches/commit/46480cac2b119aa07108806c3ccf3bf4da7329db))
* **YouTube:** External downloader was not selectable ([6752d2a](https://github.com/anddea/revanced-patches/commit/6752d2a8138a0499f5f236bccf3088314347547e))


### Features

* Align with RVX [[v5.14.1-dev.3](https://github.com/inotia00/revanced-patches/releases/tag/v5.14.1-dev.3)] ([d1f40ad](https://github.com/anddea/revanced-patches/commit/d1f40ad31aedc895cb6cc316a40fdd90f66f4700))
* **Reddit:** Add `Translations` patch ([d0ab25e](https://github.com/anddea/revanced-patches/commit/d0ab25e06d917464807fc3739cdc264a2c9e67d7))

# [3.15.0-dev.5](https://github.com/anddea/revanced-patches/compare/v3.15.0-dev.4...v3.15.0-dev.5) (2025-12-09)


### Features

* **YouTube - Swipe controls:** Add `Swipe gestures delay` instead of `Speed and seek gestures delay` ([90dcc64](https://github.com/anddea/revanced-patches/commit/90dcc64ac5b4d5cceef6caa475e4d5c4aca0578e))

# [3.15.0-dev.4](https://github.com/anddea/revanced-patches/compare/v3.15.0-dev.3...v3.15.0-dev.4) (2025-12-09)


### Features

* Align with RVX [[v5.14.1-dev.2](https://github.com/inotia00/revanced-patches/releases/tag/v5.14.1-dev.2)] ([2790767](https://github.com/anddea/revanced-patches/commit/2790767543711a8e2f16c76ab5b28a874fdd1d14))
* **YouTube - Custom branding icon:** Add `Xisr Winter` icon ([#1300](https://github.com/anddea/revanced-patches/issues/1300)) ([2fb13f0](https://github.com/anddea/revanced-patches/commit/2fb13f06e8a2227025edcc5e58da9165722ecd20))

# [3.15.0-dev.3](https://github.com/anddea/revanced-patches/compare/v3.15.0-dev.2...v3.15.0-dev.3) (2025-11-20)


### Features

* Align with RVX [[v5.14.1-dev.1](https://github.com/inotia00/revanced-patches/releases/tag/v5.14.1-dev.1)] ([ab3f98c](https://github.com/anddea/revanced-patches/commit/ab3f98cb315b9b797b44ac36d7e93c0eb742aca5))

# [3.15.0-dev.2](https://github.com/anddea/revanced-patches/compare/v3.15.0-dev.1...v3.15.0-dev.2) (2025-11-16)


### Features

* Align with RVX [[v5.13.1](https://github.com/inotia00/revanced-patches/releases/tag/v5.13.1)] ([899a8c0](https://github.com/anddea/revanced-patches/commit/899a8c0b809925ea596870f6090e277dd2ffc02f))

# [3.15.0-dev.1](https://github.com/anddea/revanced-patches/compare/v3.14.0...v3.15.0-dev.1) (2025-11-02)


### Features

* Align with RVX [[v5.13.1-dev.2](https://github.com/inotia00/revanced-patches/releases/tag/v5.13.1-dev.2)] ([b73819f](https://github.com/anddea/revanced-patches/commit/b73819f5d28b65c0c5f5b334decd0dd327cedf61))
* **YouTube - Swipe controls:** Add `Speed and seek gestures delay` setting to defer horizontal swipe gestures to prevent conflict with pinch-to-zoom ([8dfd715](https://github.com/anddea/revanced-patches/commit/8dfd715a3ff596afc6242b633480167662f3ce28))

# [3.14.0](https://github.com/anddea/revanced-patches/compare/v3.13.0...v3.14.0) (2025-10-05)


### Bug Fixes

* **NetWall - Unlock Premium:** Add signature check bypass to avoid app crashes ([decae27](https://github.com/anddea/revanced-patches/commit/decae2732d9eeaa5dd44049ad644d8d7db60ab0d))
* **Spotify - Sanitize sharing links:** Bring back original logic ([40a14f4](https://github.com/anddea/revanced-patches/commit/40a14f46aab645e51a2c64df5b466691725f9b27))
* **YouTube - Player components:** Hide new end screen cards ([4e7aeb9](https://github.com/anddea/revanced-patches/commit/4e7aeb92ba87bc47915b614fbc61a644c154cc6b))
* **YouTube - Settings:** Leaving RVX settings crashed the app ([52f912d](https://github.com/anddea/revanced-patches/commit/52f912dfe96aea04d422bb046eb21132ce8114f1))
* **YouTube:** Remove a dependency patch from the patch list ([04a99a3](https://github.com/anddea/revanced-patches/commit/04a99a39f39f97f1349deeb4f392dc1c0d37470f))


### Features

* Align with RVX [[v5.12.1-dev.1](https://github.com/inotia00/revanced-patches/releases/tag/v5.12.1-dev.1)] ([cb6e81c](https://github.com/anddea/revanced-patches/commit/cb6e81ce4dcdbb89b04b3be00c30c980073996a6))
* Align with RVX [[v5.12.1-dev.2](https://github.com/inotia00/revanced-patches/releases/tag/v5.12.1-dev.2)] ([beaea80](https://github.com/anddea/revanced-patches/commit/beaea80992dd1bdba1d8c90ff83a922d1f945bcf))
* Align with RVX [[v5.12.1-dev.4](https://github.com/inotia00/revanced-patches/releases/tag/v5.12.1-dev.4)] ([cffeb04](https://github.com/anddea/revanced-patches/commit/cffeb04471201418cb7d533533d1e42e2aaa87c9))
* Align with RVX [[v5.12.1-dev.5](https://github.com/inotia00/revanced-patches/releases/tag/v5.12.1-dev.5)] ([4c86848](https://github.com/anddea/revanced-patches/commit/4c868480db85028b3c9506e7495148cfa731eb5f))
* Align with RVX [[v5.12.1-dev.6](https://github.com/inotia00/revanced-patches/releases/tag/v5.12.1-dev.6)] ([fd42fc5](https://github.com/anddea/revanced-patches/commit/fd42fc54b19940c5e7e06fcd731a9df3e2536430))
* Align with RVX [[v5.12.1](https://github.com/inotia00/revanced-patches/releases/tag/v5.12.1)] ([d439b18](https://github.com/anddea/revanced-patches/commit/d439b18ec2e02edad41b91059e746b44ccc1051a))
* **NetWall:** Add `Unlock Premium` patch ([9f63cdc](https://github.com/anddea/revanced-patches/commit/9f63cdcd5c2c8169864a25d77606e05ee3834a0b))

# [3.14.0-dev.9](https://github.com/anddea/revanced-patches/compare/v3.14.0-dev.8...v3.14.0-dev.9) (2025-10-04)


### Features

* Align with RVX [[v5.12.1](https://github.com/inotia00/revanced-patches/releases/tag/v5.12.1)] ([d439b18](https://github.com/anddea/revanced-patches/commit/d439b18ec2e02edad41b91059e746b44ccc1051a))

# [3.14.0-dev.8](https://github.com/anddea/revanced-patches/compare/v3.14.0-dev.7...v3.14.0-dev.8) (2025-10-03)


### Bug Fixes

* **NetWall - Unlock Premium:** Add signature check bypass to avoid app crashes ([decae27](https://github.com/anddea/revanced-patches/commit/decae2732d9eeaa5dd44049ad644d8d7db60ab0d))

# [3.14.0-dev.7](https://github.com/anddea/revanced-patches/compare/v3.14.0-dev.6...v3.14.0-dev.7) (2025-10-01)


### Bug Fixes

* **Spotify - Sanitize sharing links:** Bring back original logic ([40a14f4](https://github.com/anddea/revanced-patches/commit/40a14f46aab645e51a2c64df5b466691725f9b27))


### Features

* Align with RVX [[v5.12.1-dev.6](https://github.com/inotia00/revanced-patches/releases/tag/v5.12.1-dev.6)] ([fd42fc5](https://github.com/anddea/revanced-patches/commit/fd42fc54b19940c5e7e06fcd731a9df3e2536430))
* **NetWall:** Add `Unlock Premium` patch ([9f63cdc](https://github.com/anddea/revanced-patches/commit/9f63cdcd5c2c8169864a25d77606e05ee3834a0b))

# [3.14.0-dev.6](https://github.com/anddea/revanced-patches/compare/v3.14.0-dev.5...v3.14.0-dev.6) (2025-09-28)


### Bug Fixes

* **YouTube - Player components:** Hide new end screen cards ([4e7aeb9](https://github.com/anddea/revanced-patches/commit/4e7aeb92ba87bc47915b614fbc61a644c154cc6b))


### Features

* Align with RVX [[v5.12.1-dev.5](https://github.com/inotia00/revanced-patches/releases/tag/v5.12.1-dev.5)] ([4c86848](https://github.com/anddea/revanced-patches/commit/4c868480db85028b3c9506e7495148cfa731eb5f))

# [3.14.0-dev.5](https://github.com/anddea/revanced-patches/compare/v3.14.0-dev.4...v3.14.0-dev.5) (2025-09-27)


### Bug Fixes

* **YouTube - Settings:** Leaving RVX settings crashed the app ([52f912d](https://github.com/anddea/revanced-patches/commit/52f912dfe96aea04d422bb046eb21132ce8114f1))

# [3.14.0-dev.4](https://github.com/anddea/revanced-patches/compare/v3.14.0-dev.3...v3.14.0-dev.4) (2025-09-27)


### Features

* Align with RVX [[v5.12.1-dev.4](https://github.com/inotia00/revanced-patches/releases/tag/v5.12.1-dev.4)] ([cffeb04](https://github.com/anddea/revanced-patches/commit/cffeb04471201418cb7d533533d1e42e2aaa87c9))

# [3.14.0-dev.3](https://github.com/anddea/revanced-patches/compare/v3.14.0-dev.2...v3.14.0-dev.3) (2025-09-26)


### Bug Fixes

* **YouTube:** Remove a dependency patch from the patch list ([04a99a3](https://github.com/anddea/revanced-patches/commit/04a99a39f39f97f1349deeb4f392dc1c0d37470f))

# [3.14.0-dev.2](https://github.com/anddea/revanced-patches/compare/v3.14.0-dev.1...v3.14.0-dev.2) (2025-09-26)


### Features

* Align with RVX [[v5.12.1-dev.2](https://github.com/inotia00/revanced-patches/releases/tag/v5.12.1-dev.2)] ([beaea80](https://github.com/anddea/revanced-patches/commit/beaea80992dd1bdba1d8c90ff83a922d1f945bcf))

# [3.14.0-dev.1](https://github.com/anddea/revanced-patches/compare/v3.13.0...v3.14.0-dev.1) (2025-09-24)


### Features

* Align with RVX [[v5.12.1-dev.1](https://github.com/inotia00/revanced-patches/releases/tag/v5.12.1-dev.1)] ([cb6e81c](https://github.com/anddea/revanced-patches/commit/cb6e81ce4dcdbb89b04b3be00c30c980073996a6))

# [3.13.0](https://github.com/anddea/revanced-patches/compare/v3.12.0...v3.13.0) (2025-09-17)


### Bug Fixes

* **Spotify - Lyrics search:** Debounce track metadata updates to prevent app unresponsiveness ([ef8c397](https://github.com/anddea/revanced-patches/commit/ef8c397a1ce2a2005d145e0fd045d23fd7d979c9))
* **Spotify:** Remove broken `Spoof client` patch ([6a532df](https://github.com/anddea/revanced-patches/commit/6a532df82a09a60ce385ad72fffe5c6f2a7a09ca))
* **YouTube:** Address small inconsistencies that caused the app to crash ([6a3043f](https://github.com/anddea/revanced-patches/commit/6a3043f8980783104cbc466205d38d6c0f6ba33d))


### Features

* Align with RVX [[v5.11.1-dev.1](https://github.com/inotia00/revanced-patches/releases/tag/v5.11.1-dev.1)] ([afda4b4](https://github.com/anddea/revanced-patches/commit/afda4b4fa6c3a6dd68d39f81703734806752a02b))
* Align with RVX [[v5.11.1-dev.2](https://github.com/inotia00/revanced-patches/releases/tag/v5.11.1-dev.2)] ([c2040ff](https://github.com/anddea/revanced-patches/commit/c2040ff4b964797e5a953b7c61fa0cbc31ed8d0d))
* Align with RVX [[v5.11.1](https://github.com/inotia00/revanced-patches/releases/tag/v5.11.1)] ([3787b58](https://github.com/anddea/revanced-patches/commit/3787b58dd0af32a2d419d1673df42b290bcc4d3c))
* **YouTube - Description components:** Add `Hide Hype points` setting ([12cec3f](https://github.com/anddea/revanced-patches/commit/12cec3f91afd587f1ccd263707e146e4159419bd))
* **YouTube - Feed components:** Add `Hide subscriptions section header` setting ([ea8673a](https://github.com/anddea/revanced-patches/commit/ea8673aa3e8117c52c6d03153eaaf4d5ef97b951))

# [3.13.0-dev.4](https://github.com/anddea/revanced-patches/compare/v3.13.0-dev.3...v3.13.0-dev.4) (2025-09-16)


### Bug Fixes

* **Spotify:** Remove broken `Spoof client` patch ([6a532df](https://github.com/anddea/revanced-patches/commit/6a532df82a09a60ce385ad72fffe5c6f2a7a09ca))


### Features

* Align with RVX [[v5.11.1](https://github.com/inotia00/revanced-patches/releases/tag/v5.11.1)] ([3787b58](https://github.com/anddea/revanced-patches/commit/3787b58dd0af32a2d419d1673df42b290bcc4d3c))
* **YouTube - Feed components:** Add `Hide subscriptions section header` setting ([ea8673a](https://github.com/anddea/revanced-patches/commit/ea8673aa3e8117c52c6d03153eaaf4d5ef97b951))

# [3.13.0-dev.3](https://github.com/anddea/revanced-patches/compare/v3.13.0-dev.2...v3.13.0-dev.3) (2025-09-15)


### Features

* Align with RVX [[v5.11.1-dev.2](https://github.com/inotia00/revanced-patches/releases/tag/v5.11.1-dev.2)] ([c2040ff](https://github.com/anddea/revanced-patches/commit/c2040ff4b964797e5a953b7c61fa0cbc31ed8d0d))
* **YouTube - Description components:** Add `Hide Hype points` setting ([12cec3f](https://github.com/anddea/revanced-patches/commit/12cec3f91afd587f1ccd263707e146e4159419bd))

# [3.13.0-dev.2](https://github.com/anddea/revanced-patches/compare/v3.13.0-dev.1...v3.13.0-dev.2) (2025-09-07)


### Bug Fixes

* **YouTube:** Address small inconsistencies that caused the app to crash ([6a3043f](https://github.com/anddea/revanced-patches/commit/6a3043f8980783104cbc466205d38d6c0f6ba33d))

# [3.13.0-dev.1](https://github.com/anddea/revanced-patches/compare/v3.12.0...v3.13.0-dev.1) (2025-09-07)


### Features

* Align with RVX [[v5.11.1-dev.1](https://github.com/inotia00/revanced-patches/releases/tag/v5.11.1-dev.1)] ([afda4b4](https://github.com/anddea/revanced-patches/commit/afda4b4fa6c3a6dd68d39f81703734806752a02b))

# [3.12.0](https://github.com/anddea/revanced-patches/compare/v3.11.0...v3.12.0) (2025-09-02)


### Bug Fixes

* **YouTube - Disable forced auto audio tracks:** Disable the A/B feature flag that forces localized audio ([9f8726f](https://github.com/anddea/revanced-patches/commit/9f8726f8e45df1aa6db444c035ff2620457f767e))
* **YouTube - Overlay buttons:** Correctly display Gemini and Yandex transcriptions by adding the missing layout ([70569ea](https://github.com/anddea/revanced-patches/commit/70569ea4a69abb04553d16e00e230218b14202f5))


### Features

* Align with RVX [[v5.10.1-dev.1](https://github.com/inotia00/revanced-patches/releases/tag/v5.10.1-dev.1)] ([eecc666](https://github.com/anddea/revanced-patches/commit/eecc666ba02114d53fa79989bd544de20d1e95f7))
* Align with RVX [[v5.10.1-dev.2](https://github.com/inotia00/revanced-patches/releases/tag/v5.10.1-dev.2)] ([8e0d8ed](https://github.com/anddea/revanced-patches/commit/8e0d8edeb160b02dd91d8be298462752c1c9d801))
* Align with RVX [[v5.10.1-dev.3](https://github.com/inotia00/revanced-patches/releases/tag/v5.10.1-dev.3)] ([7c3db43](https://github.com/anddea/revanced-patches/commit/7c3db43eb5b541ee6eb1eb4f2407504e260f2328))
* Align with RVX [[v5.10.1-dev.4](https://github.com/inotia00/revanced-patches/releases/tag/v5.10.1-dev.4)] ([f8995cf](https://github.com/anddea/revanced-patches/commit/f8995cf3ce974251a78f54f05d921a9558ffbe84))
* Align with RVX [[v5.10.1](https://github.com/inotia00/revanced-patches/releases/tag/v5.10.1)] ([1862ce6](https://github.com/anddea/revanced-patches/commit/1862ce6be9d7f009fce6a30e7baa55e8aca25820))
* Align with RVX [[v5.9.1-dev.3](https://github.com/inotia00/revanced-patches/releases/tag/v5.9.1-dev.3)] ([9a679c7](https://github.com/anddea/revanced-patches/commit/9a679c7aa5aa8ab20399a2f48d9f0fbbfc94aede))
* Align with RVX [[v5.9.1](https://github.com/inotia00/revanced-patches/releases/tag/v5.9.1)] ([d26c7b2](https://github.com/anddea/revanced-patches/commit/d26c7b2544887bd5498939e2da2a699286b318b0))
* **Spotify - Custom theme:** Add `Minimal icon` patch option ([bf053b1](https://github.com/anddea/revanced-patches/commit/bf053b1b184c6ef3872fcc54dc04da3ff9d8ab30))
* **Spotify:** Add support for `v9.0.66+` ([23e9559](https://github.com/anddea/revanced-patches/commit/23e95596ed9e0df315edfef2454baa982165a2b5))
* **YouTube - Hide action buttons:** Add `Hide Hype button` setting ([3b6ba4e](https://github.com/anddea/revanced-patches/commit/3b6ba4ed61f008dcab5210a845e4032f4f228fdf))
* **YouTube - Hide action buttons:** Add `Hide Promote button` setting ([95f0ae6](https://github.com/anddea/revanced-patches/commit/95f0ae65f4df779ebb5e5590c7c68015ed19cf21))
* **YouTube - Overlay buttons:** Make Gemini/Yandex transcription subtitle overlay draggable on long press ([735578a](https://github.com/anddea/revanced-patches/commit/735578a342dc322e008f46f23baaf18bc520c1d1))
* **YouTube - Queue manager:** Add `Summarize` menu item ([0e4743a](https://github.com/anddea/revanced-patches/commit/0e4743aa43f33faf3f9ae680f2a9be08f5d181b7))
* **YouTube - Shorts components:** Add `Hide comments panel` setting ([0e943e5](https://github.com/anddea/revanced-patches/commit/0e943e50bc79e8b0fd4a0ed51efe89876e791380))
* **YouTube - Swipe controls:** Add swipe distance settings for sensitivity adjustments ([db7f569](https://github.com/anddea/revanced-patches/commit/db7f5690e70ffc30c6131ac262208a36f7a70a11))

# [3.12.0-dev.12](https://github.com/anddea/revanced-patches/compare/v3.12.0-dev.11...v3.12.0-dev.12) (2025-09-01)


### Features

* Align with RVX [[v5.10.1](https://github.com/inotia00/revanced-patches/releases/tag/v5.10.1)] ([1862ce6](https://github.com/anddea/revanced-patches/commit/1862ce6be9d7f009fce6a30e7baa55e8aca25820))

# [3.12.0-dev.11](https://github.com/anddea/revanced-patches/compare/v3.12.0-dev.10...v3.12.0-dev.11) (2025-08-31)


### Features

* **YouTube - Queue manager:** Add `Summarize` menu item ([0e4743a](https://github.com/anddea/revanced-patches/commit/0e4743aa43f33faf3f9ae680f2a9be08f5d181b7))

# [3.12.0-dev.10](https://github.com/anddea/revanced-patches/compare/v3.12.0-dev.9...v3.12.0-dev.10) (2025-08-31)


### Features

* Align with RVX [[v5.10.1-dev.4](https://github.com/inotia00/revanced-patches/releases/tag/v5.10.1-dev.4)] ([f8995cf](https://github.com/anddea/revanced-patches/commit/f8995cf3ce974251a78f54f05d921a9558ffbe84))

# [3.12.0-dev.9](https://github.com/anddea/revanced-patches/compare/v3.12.0-dev.8...v3.12.0-dev.9) (2025-08-30)


### Features

* Align with RVX [[v5.10.1-dev.3](https://github.com/inotia00/revanced-patches/releases/tag/v5.10.1-dev.3)] ([7c3db43](https://github.com/anddea/revanced-patches/commit/7c3db43eb5b541ee6eb1eb4f2407504e260f2328))

# [3.12.0-dev.8](https://github.com/anddea/revanced-patches/compare/v3.12.0-dev.7...v3.12.0-dev.8) (2025-08-27)


### Features

* Align with RVX [[v5.10.1-dev.2](https://github.com/inotia00/revanced-patches/releases/tag/v5.10.1-dev.2)] ([8e0d8ed](https://github.com/anddea/revanced-patches/commit/8e0d8edeb160b02dd91d8be298462752c1c9d801))

# [3.12.0-dev.7](https://github.com/anddea/revanced-patches/compare/v3.12.0-dev.6...v3.12.0-dev.7) (2025-08-26)


### Features

* Align with RVX [[v5.10.1-dev.1](https://github.com/inotia00/revanced-patches/releases/tag/v5.10.1-dev.1)] ([eecc666](https://github.com/anddea/revanced-patches/commit/eecc666ba02114d53fa79989bd544de20d1e95f7))
* **Spotify - Custom theme:** Add `Minimal icon` patch option ([bf053b1](https://github.com/anddea/revanced-patches/commit/bf053b1b184c6ef3872fcc54dc04da3ff9d8ab30))

# [3.12.0-dev.6](https://github.com/anddea/revanced-patches/compare/v3.12.0-dev.5...v3.12.0-dev.6) (2025-08-22)


### Features

* Align with RVX [[v5.9.1](https://github.com/inotia00/revanced-patches/releases/tag/v5.9.1)] ([d26c7b2](https://github.com/anddea/revanced-patches/commit/d26c7b2544887bd5498939e2da2a699286b318b0))

# [3.12.0-dev.5](https://github.com/anddea/revanced-patches/compare/v3.12.0-dev.4...v3.12.0-dev.5) (2025-08-19)


### Features

* Align with RVX [[v5.9.1-dev.3](https://github.com/inotia00/revanced-patches/releases/tag/v5.9.1-dev.3)] ([9a679c7](https://github.com/anddea/revanced-patches/commit/9a679c7aa5aa8ab20399a2f48d9f0fbbfc94aede))
* **YouTube - Hide action buttons:** Add `Hide Promote button` setting ([95f0ae6](https://github.com/anddea/revanced-patches/commit/95f0ae65f4df779ebb5e5590c7c68015ed19cf21))

# [3.12.0-dev.4](https://github.com/anddea/revanced-patches/compare/v3.12.0-dev.3...v3.12.0-dev.4) (2025-08-15)


### Features

* **YouTube - Hide action buttons:** Add `Hide Hype button` setting ([3b6ba4e](https://github.com/anddea/revanced-patches/commit/3b6ba4ed61f008dcab5210a845e4032f4f228fdf))

# [3.12.0-dev.3](https://github.com/anddea/revanced-patches/compare/v3.12.0-dev.2...v3.12.0-dev.3) (2025-08-15)


### Features

* **Spotify:** Add support for `v9.0.66+` ([23e9559](https://github.com/anddea/revanced-patches/commit/23e95596ed9e0df315edfef2454baa982165a2b5))

# [3.12.0-dev.2](https://github.com/anddea/revanced-patches/compare/v3.12.0-dev.1...v3.12.0-dev.2) (2025-08-14)


### Features

* **YouTube - Overlay buttons:** Make Gemini/Yandex transcription subtitle overlay draggable on long press ([735578a](https://github.com/anddea/revanced-patches/commit/735578a342dc322e008f46f23baaf18bc520c1d1))

# [3.12.0-dev.1](https://github.com/anddea/revanced-patches/compare/v3.11.1-dev.1...v3.12.0-dev.1) (2025-08-13)


### Bug Fixes

* **YouTube - Disable forced auto audio tracks:** Disable the A/B feature flag that forces localized audio ([9f8726f](https://github.com/anddea/revanced-patches/commit/9f8726f8e45df1aa6db444c035ff2620457f767e))


### Features

* **YouTube - Shorts components:** Add `Hide comments panel` setting ([0e943e5](https://github.com/anddea/revanced-patches/commit/0e943e50bc79e8b0fd4a0ed51efe89876e791380))
* **YouTube - Swipe controls:** Add swipe distance settings for sensitivity adjustments ([db7f569](https://github.com/anddea/revanced-patches/commit/db7f5690e70ffc30c6131ac262208a36f7a70a11))

## [3.11.1-dev.1](https://github.com/anddea/revanced-patches/compare/v3.11.0...v3.11.1-dev.1) (2025-08-02)


### Bug Fixes

* **YouTube - Overlay buttons:** Correctly display Gemini and Yandex transcriptions by adding the missing layout ([70569ea](https://github.com/anddea/revanced-patches/commit/70569ea4a69abb04553d16e00e230218b14202f5))

# [3.11.0](https://github.com/anddea/revanced-patches/compare/v3.10.0...v3.11.0) (2025-08-01)


### Bug Fixes

* **YouTube Music - Navigation bar components:** Samples tab opens on back press when 'Replace Samples button' is enabled (v8.18+) ([b49b704](https://github.com/anddea/revanced-patches/commit/b49b70404130206654d90b839f0a1be7e2c246e3))
* **YouTube:** Allow API key export for `Return YouTube Username` (⚠️ Do not share API keys with anyone) ([7ae6867](https://github.com/anddea/revanced-patches/commit/7ae68672758ca6a76bada7c7fb96807dda3569dc))


### Features

* Align with RVX [[v5.8.1](https://github.com/inotia00/revanced-patches/releases/tag/v5.8.1)] ([6fbd725](https://github.com/anddea/revanced-patches/commit/6fbd72559373786ca6058491ae8de645b999541b))
* **Spotify - Custom theme:** Add `Icon color` and `Enable secondary background color` patch options ([56b851b](https://github.com/anddea/revanced-patches/commit/56b851bccb755f4a502ebdfdf8e81f196ba9674b))
* **YouTube - Gemini:** Update model to Gemini 2.5 Flash ([#1148](https://github.com/anddea/revanced-patches/issues/1148)) ([0f7a54b](https://github.com/anddea/revanced-patches/commit/0f7a54b6888013d3c50f4dc6c1f30c108c094436))
* **YouTube - Hide feed components:** Add `Hide "Most relevant" shelf` setting ([9785104](https://github.com/anddea/revanced-patches/commit/9785104949265692e5d65b1296d5db53b0d3b386))
* **YouTube - Overlay buttons:** Use modern dialog for the second downloader on long press ([449078d](https://github.com/anddea/revanced-patches/commit/449078d2e57e8cc153671d91caaa5ba1574b1283))

# [3.11.0-dev.3](https://github.com/anddea/revanced-patches/compare/v3.11.0-dev.2...v3.11.0-dev.3) (2025-08-01)


### Features

* **Spotify - Custom theme:** Add `Icon color` and `Enable secondary background color` patch options ([56b851b](https://github.com/anddea/revanced-patches/commit/56b851bccb755f4a502ebdfdf8e81f196ba9674b))

# [3.11.0-dev.2](https://github.com/anddea/revanced-patches/compare/v3.11.0-dev.1...v3.11.0-dev.2) (2025-07-31)


### Features

* Align with RVX [[v5.8.1](https://github.com/inotia00/revanced-patches/releases/tag/v5.8.1)] ([6fbd725](https://github.com/anddea/revanced-patches/commit/6fbd72559373786ca6058491ae8de645b999541b))
* **YouTube - Hide feed components:** Add `Hide "Most relevant" shelf` setting ([9785104](https://github.com/anddea/revanced-patches/commit/9785104949265692e5d65b1296d5db53b0d3b386))

# [3.11.0-dev.1](https://github.com/anddea/revanced-patches/compare/v3.10.0...v3.11.0-dev.1) (2025-07-23)


### Bug Fixes

* **YouTube Music - Navigation bar components:** Samples tab opens on back press when 'Replace Samples button' is enabled (v8.18+) ([b49b704](https://github.com/anddea/revanced-patches/commit/b49b70404130206654d90b839f0a1be7e2c246e3))
* **YouTube:** Allow API key export for `Return YouTube Username` (⚠️ Do not share API keys with anyone) ([7ae6867](https://github.com/anddea/revanced-patches/commit/7ae68672758ca6a76bada7c7fb96807dda3569dc))


### Features

* **YouTube - Gemini:** Update model to Gemini 2.5 Flash ([#1148](https://github.com/anddea/revanced-patches/issues/1148)) ([0f7a54b](https://github.com/anddea/revanced-patches/commit/0f7a54b6888013d3c50f4dc6c1f30c108c094436))
* **YouTube - Overlay buttons:** Use modern dialog for the second downloader on long press ([449078d](https://github.com/anddea/revanced-patches/commit/449078d2e57e8cc153671d91caaa5ba1574b1283))

# [3.10.0](https://github.com/anddea/revanced-patches/compare/v3.9.0...v3.10.0) (2025-07-17)


### Bug Fixes

* **Spotify - Lyrics search:** Add persistence for floating lyrics search button position across sessions ([02658ff](https://github.com/anddea/revanced-patches/commit/02658ff15e1bf477673493691211fad41c36af96))
* **YouTube - Hide feed components:** Fix the issue of related videos overlapping the seekbar in fullscreen mode ([11096d2](https://github.com/anddea/revanced-patches/commit/11096d280eee01b095b8c0683670ef8b75ebb616))
* **YouTube - Toolbar components:** The `Replace Create button` setting did not update the icon in some versions ([3600699](https://github.com/anddea/revanced-patches/commit/3600699dddb73c6003cde12a419cabf1f71f7c75))
* **YouTube Music:** 8.16+ crashed on like/dislike ([4ac726e](https://github.com/anddea/revanced-patches/commit/4ac726e367f828d92b2bb8309b65179657e77029))
* **YouTube:** Fix hiding some elements in newer versions ([908d4a3](https://github.com/anddea/revanced-patches/commit/908d4a35a158c1b8e936be25a44b34552962c6fc))
* **YouTube:** Support A/B Shorts layout for RYD and component hiding ([1bc7eac](https://github.com/anddea/revanced-patches/commit/1bc7eac9a19ab7ce82935bf0bf232fc234be2630))


### Features

* Align with RVX ([v5.7.1](https://github.com/inotia00/revanced-patches/releases/tag/v5.7.1)) ([2d9f71c](https://github.com/anddea/revanced-patches/commit/2d9f71cf0f446438929a0eb747c0cf88058e154a))
* **Spotify:** Add `Change lyrics provider` patch ([d3a7a69](https://github.com/anddea/revanced-patches/commit/d3a7a69f41a415f65a6ac9b3b996a545d6789b7e))
* **Spotify:** Add `Fix Facebook login` patch ([ef1aff8](https://github.com/anddea/revanced-patches/commit/ef1aff87effe7a32a8305a6d4828f9f54f8bbd48))
* **Spotify:** Add `Spoof client` patch ([bb74b5c](https://github.com/anddea/revanced-patches/commit/bb74b5c886fb9a8f0bcf735ebdb69a1da8ffe04e))
* **YouTube - Hide player buttons:** Add `Hide player control buttons background` setting ([9e869e8](https://github.com/anddea/revanced-patches/commit/9e869e83787757041a32f4e15b3f34fcb25b6cc6))
* **YouTube - Hide Shorts components:** Add "Hide preview comment" option ([cb94178](https://github.com/anddea/revanced-patches/commit/cb94178be4ff5a11ac3a7692fe83d655ad589675))
* **YouTube - Playback Speed:** Use modern custom speed dialog ([556a6f0](https://github.com/anddea/revanced-patches/commit/556a6f012b7cd0097fd492e867c6701022c36777))
* **YouTube - Shorts Components:** Add `Hide hashtag button` setting ([b68d4f3](https://github.com/anddea/revanced-patches/commit/b68d4f350bc65ca5479a4320bfe93df649586204))
* **YouTube - Shorts components:** Add `Hide new posts button` setting ([6e4a191](https://github.com/anddea/revanced-patches/commit/6e4a191ae4d3f3eca7df0715cd396a1d92d8806c))
* **YouTube - Swipe controls:** Add more customizations ([f1519ad](https://github.com/anddea/revanced-patches/commit/f1519ad099fa74565f68923c1efb4b9a443c7af1))
* **YouTube Music:** Add support for a wider range of versions (up to 8.18) ([a6ae82f](https://github.com/anddea/revanced-patches/commit/a6ae82f7381f9e61e6b98b1d3123da9984999e5c))
* **YouTube Music:** Add support for a wider range of versions (up to 8.24) ([ffbb73a](https://github.com/anddea/revanced-patches/commit/ffbb73ab2241bd8c0c0b48053a98391263cda8a7))
* **YouTube:** Add support for a wider range of versions (up to 20.16) ([568261e](https://github.com/anddea/revanced-patches/commit/568261e315a3a639129c790430f8dabacf2322ba))
* **YouTube:** Add support for a wider range of versions (up to 20.21) ([3a726b3](https://github.com/anddea/revanced-patches/commit/3a726b3556dca35ed186c6f10c115079345a8eef))

# [3.10.0-dev.7](https://github.com/anddea/revanced-patches/compare/v3.10.0-dev.6...v3.10.0-dev.7) (2025-07-16)


### Bug Fixes

* **YouTube:** Fix hiding some elements in newer versions ([908d4a3](https://github.com/anddea/revanced-patches/commit/908d4a35a158c1b8e936be25a44b34552962c6fc))

# [3.10.0-dev.6](https://github.com/anddea/revanced-patches/compare/v3.10.0-dev.5...v3.10.0-dev.6) (2025-07-16)


### Bug Fixes

* **Spotify - Lyrics search:** Add persistence for floating lyrics search button position across sessions ([02658ff](https://github.com/anddea/revanced-patches/commit/02658ff15e1bf477673493691211fad41c36af96))


### Features

* Align with RVX ([v5.7.1](https://github.com/inotia00/revanced-patches/releases/tag/v5.7.1)) ([2d9f71c](https://github.com/anddea/revanced-patches/commit/2d9f71cf0f446438929a0eb747c0cf88058e154a))
* **Spotify:** Add `Spoof client` patch ([bb74b5c](https://github.com/anddea/revanced-patches/commit/bb74b5c886fb9a8f0bcf735ebdb69a1da8ffe04e))

# [3.10.0-dev.5](https://github.com/anddea/revanced-patches/compare/v3.10.0-dev.4...v3.10.0-dev.5) (2025-06-22)


### Bug Fixes

* **YouTube - Hide feed components:** Fix the issue of related videos overlapping the seekbar in fullscreen mode ([11096d2](https://github.com/anddea/revanced-patches/commit/11096d280eee01b095b8c0683670ef8b75ebb616))


### Features

* **YouTube Music:** Add support for a wider range of versions (up to 8.24) ([ffbb73a](https://github.com/anddea/revanced-patches/commit/ffbb73ab2241bd8c0c0b48053a98391263cda8a7))

# [3.10.0-dev.4](https://github.com/anddea/revanced-patches/compare/v3.10.0-dev.3...v3.10.0-dev.4) (2025-06-13)


### Bug Fixes

* **YouTube - Toolbar components:** The `Replace Create button` setting did not update the icon in some versions ([3600699](https://github.com/anddea/revanced-patches/commit/3600699dddb73c6003cde12a419cabf1f71f7c75))


### Features

* **Spotify:** Add `Change lyrics provider` patch ([d3a7a69](https://github.com/anddea/revanced-patches/commit/d3a7a69f41a415f65a6ac9b3b996a545d6789b7e))
* **YouTube - Hide player buttons:** Add `Hide player control buttons background` setting ([9e869e8](https://github.com/anddea/revanced-patches/commit/9e869e83787757041a32f4e15b3f34fcb25b6cc6))
* **YouTube - Shorts Components:** Add `Hide hashtag button` setting ([b68d4f3](https://github.com/anddea/revanced-patches/commit/b68d4f350bc65ca5479a4320bfe93df649586204))

# [3.10.0-dev.3](https://github.com/anddea/revanced-patches/compare/v3.10.0-dev.2...v3.10.0-dev.3) (2025-06-07)


### Bug Fixes

* **YouTube Music:** 8.16+ crashed on like/dislike ([4ac726e](https://github.com/anddea/revanced-patches/commit/4ac726e367f828d92b2bb8309b65179657e77029))


### Features

* **YouTube - Shorts components:** Add `Hide new posts button` setting ([6e4a191](https://github.com/anddea/revanced-patches/commit/6e4a191ae4d3f3eca7df0715cd396a1d92d8806c))

# [3.10.0-dev.2](https://github.com/anddea/revanced-patches/compare/v3.10.0-dev.1...v3.10.0-dev.2) (2025-06-06)


### Bug Fixes

* **YouTube:** Support A/B Shorts layout for RYD and component hiding ([1bc7eac](https://github.com/anddea/revanced-patches/commit/1bc7eac9a19ab7ce82935bf0bf232fc234be2630))


### Features

* **YouTube - Hide Shorts components:** Add "Hide preview comment" option ([cb94178](https://github.com/anddea/revanced-patches/commit/cb94178be4ff5a11ac3a7692fe83d655ad589675))
* **YouTube - Playback Speed:** Use modern custom speed dialog ([556a6f0](https://github.com/anddea/revanced-patches/commit/556a6f012b7cd0097fd492e867c6701022c36777))
* **YouTube Music:** Add support for a wider range of versions (up to 8.18) ([a6ae82f](https://github.com/anddea/revanced-patches/commit/a6ae82f7381f9e61e6b98b1d3123da9984999e5c))
* **YouTube:** Add support for a wider range of versions (up to 20.21) ([3a726b3](https://github.com/anddea/revanced-patches/commit/3a726b3556dca35ed186c6f10c115079345a8eef))

# [3.10.0-dev.1](https://github.com/anddea/revanced-patches/compare/v3.9.0...v3.10.0-dev.1) (2025-05-31)


### Features

* **Spotify:** Add `Fix Facebook login` patch ([ef1aff8](https://github.com/anddea/revanced-patches/commit/ef1aff87effe7a32a8305a6d4828f9f54f8bbd48))
* **YouTube - Swipe controls:** Add more customizations ([f1519ad](https://github.com/anddea/revanced-patches/commit/f1519ad099fa74565f68923c1efb4b9a443c7af1))
* **YouTube:** Add support for a wider range of versions (up to 20.16) ([568261e](https://github.com/anddea/revanced-patches/commit/568261e315a3a639129c790430f8dabacf2322ba))

# [3.9.0](https://github.com/anddea/revanced-patches/compare/v3.8.0...v3.9.0) (2025-05-22)


### Bug Fixes

* **Spotify - Remove Create tab:** Remove old instruction that no longer relevant to fix issues with notification player ([ae1e806](https://github.com/anddea/revanced-patches/commit/ae1e8068e7cd9be356a1d12453f741dc429d8478))
* **YouTube - Custom branding icon:** Resolve patch failure for some icons ([2c4e604](https://github.com/anddea/revanced-patches/commit/2c4e6044ff96bdfb545d04551f873ed080c39eaa))
* **YouTube - Overlay buttons:** Fix Whitelist not working for playback speed ([bc95be1](https://github.com/anddea/revanced-patches/commit/bc95be1c6895e9f47425223b13c0a16ee8c6eeed))
* **YouTube - Overlay buttons:** Whitelisted channels could not be imported or exported ([966a84b](https://github.com/anddea/revanced-patches/commit/966a84bf5b3d34800d83706e62cf73d0c095e43f))
* **YouTube - Settings:** Potential crash related to color preferences ([89dd672](https://github.com/anddea/revanced-patches/commit/89dd672f024d0edb743ae183fe1468be10b57c6f))


### Features

* **Spotify:** Add `Fix third party launchers widgets` patch ([#4893](https://github.com/anddea/revanced-patches/issues/4893)) ([eb72ee6](https://github.com/anddea/revanced-patches/commit/eb72ee67de2128cd52b3817898015c1e5e8f1a50))
* **YouTube - Hide description components:** Add `Hide Ask section` setting ([b187e6f](https://github.com/anddea/revanced-patches/commit/b187e6f8712c8c3039d20fd279c8fe9a9485f125))
* **YouTube - Settings:** Add search history and result highlighting to the settings search ([d82f279](https://github.com/anddea/revanced-patches/commit/d82f279a75415405d3e0480fc71c9a42a87bd862))

# [3.9.0-dev.2](https://github.com/anddea/revanced-patches/compare/v3.9.0-dev.1...v3.9.0-dev.2) (2025-05-21)


### Bug Fixes

* **YouTube - Custom branding icon:** Resolve patch failure for some icons ([2c4e604](https://github.com/anddea/revanced-patches/commit/2c4e6044ff96bdfb545d04551f873ed080c39eaa))
* **YouTube - Settings:** Potential crash related to color preferences ([89dd672](https://github.com/anddea/revanced-patches/commit/89dd672f024d0edb743ae183fe1468be10b57c6f))

# [3.9.0-dev.1](https://github.com/anddea/revanced-patches/compare/v3.8.1-dev.1...v3.9.0-dev.1) (2025-05-17)


### Bug Fixes

* **YouTube - Overlay buttons:** Whitelisted channels could not be imported or exported ([966a84b](https://github.com/anddea/revanced-patches/commit/966a84bf5b3d34800d83706e62cf73d0c095e43f))


### Features

* **Spotify:** Add `Fix third party launchers widgets` patch ([#4893](https://github.com/anddea/revanced-patches/issues/4893)) ([eb72ee6](https://github.com/anddea/revanced-patches/commit/eb72ee67de2128cd52b3817898015c1e5e8f1a50))
* **YouTube - Hide description components:** Add `Hide Ask section` setting ([b187e6f](https://github.com/anddea/revanced-patches/commit/b187e6f8712c8c3039d20fd279c8fe9a9485f125))
* **YouTube - Settings:** Add search history and result highlighting to the settings search ([d82f279](https://github.com/anddea/revanced-patches/commit/d82f279a75415405d3e0480fc71c9a42a87bd862))

## [3.8.1-dev.1](https://github.com/anddea/revanced-patches/compare/v3.8.0...v3.8.1-dev.1) (2025-05-10)


### Bug Fixes

* **Spotify - Remove Create tab:** Remove old instruction that no longer relevant to fix issues with notification player ([ae1e806](https://github.com/anddea/revanced-patches/commit/ae1e8068e7cd9be356a1d12453f741dc429d8478))
* **YouTube - Overlay buttons:** Fix Whitelist not working for playback speed ([bc95be1](https://github.com/anddea/revanced-patches/commit/bc95be1c6895e9f47425223b13c0a16ee8c6eeed))

# [3.8.0](https://github.com/anddea/revanced-patches/compare/v3.7.0...v3.8.0) (2025-05-09)


### Bug Fixes

* **Spotify - Unlock Spotify Premium:** Remove pop up premium ads ([f4088ae](https://github.com/anddea/revanced-patches/commit/f4088aef5a3dda2fd91b322872dfabf87e8ce3fb))
* **YouTube - Overlay buttons:** Use Gemini 2.0 Flash model for summaries to prevent 'Deadline expired' errors ([237673b](https://github.com/anddea/revanced-patches/commit/237673be32c108aa755be4ed8a287364a9ac4634))


### Features

* **YouTube - Overlay buttons:** Disable safety settings for Gemini ([9439b1f](https://github.com/anddea/revanced-patches/commit/9439b1fb6be59a4e8b9635844db05569fef29e97))
* **YouTube - Settings:** Make categories clickable in search results ([569731c](https://github.com/anddea/revanced-patches/commit/569731c2dc91bdac81e0a0599bba8fb2d29e432b))

# [3.8.0-dev.2](https://github.com/anddea/revanced-patches/compare/v3.8.0-dev.1...v3.8.0-dev.2) (2025-05-08)


### Features

* **YouTube - Overlay buttons:** Disable safety settings for Gemini ([9439b1f](https://github.com/anddea/revanced-patches/commit/9439b1fb6be59a4e8b9635844db05569fef29e97))

# [3.8.0-dev.1](https://github.com/anddea/revanced-patches/compare/v3.7.0...v3.8.0-dev.1) (2025-05-07)


### Bug Fixes

* **Spotify - Unlock Spotify Premium:** Remove pop up premium ads ([f4088ae](https://github.com/anddea/revanced-patches/commit/f4088aef5a3dda2fd91b322872dfabf87e8ce3fb))
* **YouTube - Overlay buttons:** Use Gemini 2.0 Flash model for summaries to prevent 'Deadline expired' errors ([237673b](https://github.com/anddea/revanced-patches/commit/237673be32c108aa755be4ed8a287364a9ac4634))


### Features

* **YouTube - Settings:** Make categories clickable in search results ([569731c](https://github.com/anddea/revanced-patches/commit/569731c2dc91bdac81e0a0599bba8fb2d29e432b))

# [3.7.0](https://github.com/anddea/revanced-patches/compare/v3.6.0...v3.7.0) (2025-04-24)


### Bug Fixes

* **Spotify - Lyrics search:** Minimize the `Search Lyrics` panel into a draggable floating button when the close button is clicked ([23f689f](https://github.com/anddea/revanced-patches/commit/23f689f5dfbd2f220c3b55bf83e615b1c67840ef))
* **Spotify - Remove Create tab:** New method to remove the Create tab ([a06bf40](https://github.com/anddea/revanced-patches/commit/a06bf408bddf46a17382e3b0d12236a1401cff4a))
* **Spotify - Unlock Spotify Premium:** Remove premium restriction for 'Spotify Connect' ([83bd376](https://github.com/anddea/revanced-patches/commit/83bd376fc32fed8be7007ff81431704b070f14db))
* **Spotify - Unlock Spotify Premium:** Remove restrictions for Google voice assistant ([13d4a42](https://github.com/anddea/revanced-patches/commit/13d4a42b9274816a5dbd50e5e3aa30a17d254169))
* **Spotify:** Fix login by replacing `Spoof signature` patch with new `Spoof package info` patch ([06b96db](https://github.com/anddea/revanced-patches/commit/06b96dbd96460088a49c6b18c1e4f7f5f41622b5))
* **YouTube - Overlay buttons:** Fix small Gemini issues ([d44664c](https://github.com/anddea/revanced-patches/commit/d44664c12e0e13144240137ebd7f40a899531df9))
* **YouTube - Overlay buttons:** Open the link to get a Gemini API key by clicking the About preference ([56974dc](https://github.com/anddea/revanced-patches/commit/56974dce34ff47e860699bdebd643ade0b6e5c55))


### Features

* **Spotify - Custom theme:** Add option to use unmodified player background gradient ([913d371](https://github.com/anddea/revanced-patches/commit/913d37134d5926005f4024b4666362239ac709e8))
* **Spotify - Lyrics search:** Add a button to search for song meanings on Songtell, and make the `Lyrics Search` panel less intrusive ([9e8b87f](https://github.com/anddea/revanced-patches/commit/9e8b87fb3af5779697cf1880552ab98feac5de61))
* **Spotify:** Add `Lyrics search` patch ([b45f417](https://github.com/anddea/revanced-patches/commit/b45f4175b73833a838526e66b111192f501e0d4b))
* **YouTube - Overlay buttons:** Add Gemini Transcription on long press & add Gemini Summary to Shorts custom actions ([917d02d](https://github.com/anddea/revanced-patches/commit/917d02d4711034165d3f2f3a0809f9c2b6f33731))
* **YouTube - Overlay buttons:** Add Gemini translation for languages not supported by Yandex transcription ([ac016e5](https://github.com/anddea/revanced-patches/commit/ac016e5bdd80f462873d1ff713c915755430eaa7))
* **YouTube - Overlay buttons:** Update Gemini to 2.5 Flash (CoT disabled) & add `Yandex transcription` setting for Gemini button ([9b84670](https://github.com/anddea/revanced-patches/commit/9b846701de4ce0c4ec47665704728834a03f6359))

# [3.7.0-dev.9](https://github.com/anddea/revanced-patches/compare/v3.7.0-dev.8...v3.7.0-dev.9) (2025-04-22)


### Features

* **YouTube - Overlay buttons:** Add Gemini translation for languages not supported by Yandex transcription ([ac016e5](https://github.com/anddea/revanced-patches/commit/ac016e5bdd80f462873d1ff713c915755430eaa7))

# [3.7.0-dev.8](https://github.com/anddea/revanced-patches/compare/v3.7.0-dev.7...v3.7.0-dev.8) (2025-04-20)


### Features

* **YouTube - Overlay buttons:** Update Gemini to 2.5 Flash (CoT disabled) & add `Yandex transcription` setting for Gemini button ([9b84670](https://github.com/anddea/revanced-patches/commit/9b846701de4ce0c4ec47665704728834a03f6359))

# [3.7.0-dev.7](https://github.com/anddea/revanced-patches/compare/v3.7.0-dev.6...v3.7.0-dev.7) (2025-04-17)


### Features

* **Spotify - Lyrics search:** Add a button to search for song meanings on Songtell, and make the `Lyrics Search` panel less intrusive ([9e8b87f](https://github.com/anddea/revanced-patches/commit/9e8b87fb3af5779697cf1880552ab98feac5de61))

# [3.7.0-dev.6](https://github.com/anddea/revanced-patches/compare/v3.7.0-dev.5...v3.7.0-dev.6) (2025-04-16)


### Bug Fixes

* **Spotify - Lyrics search:** Minimize the `Search Lyrics` panel into a draggable floating button when the close button is clicked ([23f689f](https://github.com/anddea/revanced-patches/commit/23f689f5dfbd2f220c3b55bf83e615b1c67840ef))
* **Spotify:** Fix login by replacing `Spoof signature` patch with new `Spoof package info` patch ([06b96db](https://github.com/anddea/revanced-patches/commit/06b96dbd96460088a49c6b18c1e4f7f5f41622b5))

# [3.7.0-dev.5](https://github.com/anddea/revanced-patches/compare/v3.7.0-dev.4...v3.7.0-dev.5) (2025-04-14)


### Bug Fixes

* **Spotify - Remove Create tab:** New method to remove the Create tab ([a06bf40](https://github.com/anddea/revanced-patches/commit/a06bf408bddf46a17382e3b0d12236a1401cff4a))
* **Spotify - Unlock Spotify Premium:** Remove premium restriction for 'Spotify Connect' ([83bd376](https://github.com/anddea/revanced-patches/commit/83bd376fc32fed8be7007ff81431704b070f14db))
* **Spotify - Unlock Spotify Premium:** Remove restrictions for Google voice assistant ([13d4a42](https://github.com/anddea/revanced-patches/commit/13d4a42b9274816a5dbd50e5e3aa30a17d254169))


### Features

* **Spotify - Custom theme:** Add option to use unmodified player background gradient ([913d371](https://github.com/anddea/revanced-patches/commit/913d37134d5926005f4024b4666362239ac709e8))

# [3.7.0-dev.4](https://github.com/anddea/revanced-patches/compare/v3.7.0-dev.3...v3.7.0-dev.4) (2025-04-12)


### Features

* **Spotify:** Add `Lyrics search` patch ([b45f417](https://github.com/anddea/revanced-patches/commit/b45f4175b73833a838526e66b111192f501e0d4b))

# [3.7.0-dev.3](https://github.com/anddea/revanced-patches/compare/v3.7.0-dev.2...v3.7.0-dev.3) (2025-04-11)


### Bug Fixes

* **YouTube - Overlay buttons:** Open the link to get a Gemini API key by clicking the About preference ([56974dc](https://github.com/anddea/revanced-patches/commit/56974dce34ff47e860699bdebd643ade0b6e5c55))

# [3.7.0-dev.2](https://github.com/anddea/revanced-patches/compare/v3.7.0-dev.1...v3.7.0-dev.2) (2025-04-11)


### Bug Fixes

* **YouTube - Overlay buttons:** Fix small Gemini issues ([d44664c](https://github.com/anddea/revanced-patches/commit/d44664c12e0e13144240137ebd7f40a899531df9))

# [3.7.0-dev.1](https://github.com/anddea/revanced-patches/compare/v3.6.0...v3.7.0-dev.1) (2025-04-10)


### Features

* **YouTube - Overlay buttons:** Add Gemini Transcription on long press & add Gemini Summary to Shorts custom actions ([917d02d](https://github.com/anddea/revanced-patches/commit/917d02d4711034165d3f2f3a0809f9c2b6f33731))

# [3.6.0](https://github.com/anddea/revanced-patches/compare/v3.5.0...v3.6.0) (2025-04-08)


### Bug Fixes

* **Spotify - Custom theme:** Override more color resources ([0af8762](https://github.com/anddea/revanced-patches/commit/0af8762d14c3ee75b508c56ebd3f00782f9a7901))
* **Spotify - Remove Create tab:** Fix patch not working ([c56bc72](https://github.com/anddea/revanced-patches/commit/c56bc723f284ad8b66d94dc4d961bc31204b5b32))
* **YouTube - Overlay buttons:** Fix long press external downloader ([da0fa86](https://github.com/anddea/revanced-patches/commit/da0fa860b88bf467598269b550a82833c5ca0f49))
* **YouTube - Visual preferences icons:** Fix wrong key causing app crash ([62b0f5c](https://github.com/anddea/revanced-patches/commit/62b0f5c2b1aca9f5e17526f4381fe073bb83feaf))


### Features

* **GmsCore support:** Add `Patch all manifest components` patch option ([203a22f](https://github.com/anddea/revanced-patches/commit/203a22f06b33262fb73f0be6576cd420157da64f))
* **Reddit:** Add support version `2025.12.0` ([6460360](https://github.com/anddea/revanced-patches/commit/6460360781589fa4733b3278801bd4d111a475fb))
* **Spotify:** Add `Sanitize sharing links` patch ([dfd7461](https://github.com/anddea/revanced-patches/commit/dfd7461ad6e0b93ffa5b3cfb8181c12c5a35e8a2))
* **Spotify:** Add Spotify patches ([0e58253](https://github.com/anddea/revanced-patches/commit/0e582531e9a1f0bc4c5cd1530ec92b955191be3b))
* **Spotify:** Remove ads sections from home ([aa45158](https://github.com/anddea/revanced-patches/commit/aa451582ed797b9a33ef02a9823be40d36b5352e))
* **Universal:** Add `Disable edge-to-edge display` patch ([cdae664](https://github.com/anddea/revanced-patches/commit/cdae664d91b5a8be6e7435b007084f697e93e732))
* **YouTube - Hook download actions, Overlay buttons:** Add `Add to queue and reload video` and `Remove from queue and reload video` settings, fixed a bug where the queue was unavailable under certain conditions ([d6b6ded](https://github.com/anddea/revanced-patches/commit/d6b6deda56f7b32e8f6eef01ff993ac93bbdccfb))
* **YouTube - Hook download actions, Overlay buttons:** Add `Queue manager` setting (Experimental) ([d081d7b](https://github.com/anddea/revanced-patches/commit/d081d7b845aa8e925231370b2ae50e2d2f38555b))
* **YouTube - Navigation bar components:** Add Cairo icon (Library tab) ([8d16ee5](https://github.com/anddea/revanced-patches/commit/8d16ee52b322443ff8576ed32ff23d42654b1396))
* **YouTube - Overlay buttons:** Add `Gemini` to summarize video ([ef2987b](https://github.com/anddea/revanced-patches/commit/ef2987bdb0796dedcc92ec943033861c467ede57))
* **YouTube - Settings:** Add `App name`, `App version` and `Patched date` to patch information ([025d9ff](https://github.com/anddea/revanced-patches/commit/025d9ff7f54d091748ad03f4ef4037423c99f63c))
* **YouTube - Spoof streaming data:** Add `Use iOS client` patch option ([60d9072](https://github.com/anddea/revanced-patches/commit/60d9072996e54fea30d9c12282852335d4d525fe))
* **YouTube - Swipe controls:** Add `Switch speed and seek gestures` setting ([71c8b5b](https://github.com/anddea/revanced-patches/commit/71c8b5b444b2cedb66c38be36da30ea2a1dd197a))
* **YouTube Music - Hide layout components:** Add `Hide search button` setting ([3b419aa](https://github.com/anddea/revanced-patches/commit/3b419aa910ba10efbab3066b6261688d0a34c351))
* **YouTube Music:** Add support version `8.12.53` ([414dac9](https://github.com/anddea/revanced-patches/commit/414dac974061e2c0a237972ce6b9920d1810cf16))
* **YouTube:** Add `Disable layout updates` patch ([090acb7](https://github.com/anddea/revanced-patches/commit/090acb774845d8c4c0ba18e317edeb5849dae5e4))
* **YouTube:** Add support for a wider range of versions (up to 20.12) ([242cdc9](https://github.com/anddea/revanced-patches/commit/242cdc976a999b20e031b6c68a9c47d4dcef2afb))
* **YouTube:** Add support version `20.03.43` ([8d56e2e](https://github.com/anddea/revanced-patches/commit/8d56e2ea123cdfd81bd78460e164f4ad87ae6434))
* **YouTube:** Remove support version `20.03.43` ([c83ed0b](https://github.com/anddea/revanced-patches/commit/c83ed0be9019059b573e72adebcc7d6baf607edd))

# [3.6.0-dev.9](https://github.com/anddea/revanced-patches/compare/v3.6.0-dev.8...v3.6.0-dev.9) (2025-04-07)


### Features

* **Spotify:** Add `Sanitize sharing links` patch ([dfd7461](https://github.com/anddea/revanced-patches/commit/dfd7461ad6e0b93ffa5b3cfb8181c12c5a35e8a2))

# [3.6.0-dev.8](https://github.com/anddea/revanced-patches/compare/v3.6.0-dev.7...v3.6.0-dev.8) (2025-04-05)


### Features

* **Spotify:** Remove ads sections from home ([aa45158](https://github.com/anddea/revanced-patches/commit/aa451582ed797b9a33ef02a9823be40d36b5352e))
* **YouTube - Overlay buttons:** Add `Gemini` to summarize video ([ef2987b](https://github.com/anddea/revanced-patches/commit/ef2987bdb0796dedcc92ec943033861c467ede57))

# [3.6.0-dev.7](https://github.com/anddea/revanced-patches/compare/v3.6.0-dev.6...v3.6.0-dev.7) (2025-04-04)


### Bug Fixes

* **Spotify - Custom theme:** Override more color resources ([0af8762](https://github.com/anddea/revanced-patches/commit/0af8762d14c3ee75b508c56ebd3f00782f9a7901))


### Features

* **GmsCore support:** Add `Patch all manifest components` patch option ([203a22f](https://github.com/anddea/revanced-patches/commit/203a22f06b33262fb73f0be6576cd420157da64f))
* **YouTube - Swipe controls:** Add `Switch speed and seek gestures` setting ([71c8b5b](https://github.com/anddea/revanced-patches/commit/71c8b5b444b2cedb66c38be36da30ea2a1dd197a))

# [3.6.0-dev.6](https://github.com/anddea/revanced-patches/compare/v3.6.0-dev.5...v3.6.0-dev.6) (2025-03-31)


### Features

* **YouTube - Hook download actions, Overlay buttons:** Add `Add to queue and reload video` and `Remove from queue and reload video` settings, fixed a bug where the queue was unavailable under certain conditions ([d6b6ded](https://github.com/anddea/revanced-patches/commit/d6b6deda56f7b32e8f6eef01ff993ac93bbdccfb))
* **YouTube - Settings:** Add `App name`, `App version` and `Patched date` to patch information ([025d9ff](https://github.com/anddea/revanced-patches/commit/025d9ff7f54d091748ad03f4ef4037423c99f63c))

# [3.6.0-dev.5](https://github.com/anddea/revanced-patches/compare/v3.6.0-dev.4...v3.6.0-dev.5) (2025-03-31)


### Features

* **YouTube:** Remove support version `20.03.43` ([c83ed0b](https://github.com/anddea/revanced-patches/commit/c83ed0be9019059b573e72adebcc7d6baf607edd))

# [3.6.0-dev.4](https://github.com/anddea/revanced-patches/compare/v3.6.0-dev.3...v3.6.0-dev.4) (2025-03-29)


### Bug Fixes

* **YouTube - Overlay buttons:** Fix long press external downloader ([da0fa86](https://github.com/anddea/revanced-patches/commit/da0fa860b88bf467598269b550a82833c5ca0f49))

# [3.6.0-dev.3](https://github.com/anddea/revanced-patches/compare/v3.6.0-dev.2...v3.6.0-dev.3) (2025-03-29)


### Bug Fixes

* **Spotify - Remove Create tab:** Fix patch not working ([c56bc72](https://github.com/anddea/revanced-patches/commit/c56bc723f284ad8b66d94dc4d961bc31204b5b32))

# [3.6.0-dev.2](https://github.com/anddea/revanced-patches/compare/v3.6.0-dev.1...v3.6.0-dev.2) (2025-03-29)


### Bug Fixes

* **YouTube - Visual preferences icons:** Fix wrong key causing app crash ([62b0f5c](https://github.com/anddea/revanced-patches/commit/62b0f5c2b1aca9f5e17526f4381fe073bb83feaf))

# [3.6.0-dev.1](https://github.com/anddea/revanced-patches/compare/v3.5.0...v3.6.0-dev.1) (2025-03-29)


### Features

* **Reddit:** Add support version `2025.12.0` ([6460360](https://github.com/anddea/revanced-patches/commit/6460360781589fa4733b3278801bd4d111a475fb))
* **Spotify:** Add Spotify patches ([0e58253](https://github.com/anddea/revanced-patches/commit/0e582531e9a1f0bc4c5cd1530ec92b955191be3b))
* **Universal:** Add `Disable edge-to-edge display` patch ([cdae664](https://github.com/anddea/revanced-patches/commit/cdae664d91b5a8be6e7435b007084f697e93e732))
* **YouTube - Hook download actions, Overlay buttons:** Add `Queue manager` setting (Experimental) ([d081d7b](https://github.com/anddea/revanced-patches/commit/d081d7b845aa8e925231370b2ae50e2d2f38555b))
* **YouTube - Navigation bar components:** Add Cairo icon (Library tab) ([8d16ee5](https://github.com/anddea/revanced-patches/commit/8d16ee52b322443ff8576ed32ff23d42654b1396))
* **YouTube - Spoof streaming data:** Add `Use iOS client` patch option ([60d9072](https://github.com/anddea/revanced-patches/commit/60d9072996e54fea30d9c12282852335d4d525fe))
* **YouTube Music - Hide layout components:** Add `Hide search button` setting ([3b419aa](https://github.com/anddea/revanced-patches/commit/3b419aa910ba10efbab3066b6261688d0a34c351))
* **YouTube Music:** Add support version `8.12.53` ([414dac9](https://github.com/anddea/revanced-patches/commit/414dac974061e2c0a237972ce6b9920d1810cf16))
* **YouTube:** Add `Disable layout updates` patch ([090acb7](https://github.com/anddea/revanced-patches/commit/090acb774845d8c4c0ba18e317edeb5849dae5e4))
* **YouTube:** Add support for a wider range of versions (up to 20.12) ([242cdc9](https://github.com/anddea/revanced-patches/commit/242cdc976a999b20e031b6c68a9c47d4dcef2afb))
* **YouTube:** Add support version `20.03.43` ([8d56e2e](https://github.com/anddea/revanced-patches/commit/8d56e2ea123cdfd81bd78460e164f4ad87ae6434))

# [3.5.0](https://github.com/anddea/revanced-patches/compare/v3.4.0...v3.5.0) (2025-03-23)


### Bug Fixes

* **YouTube - Swipe controls:** Horizontal swipe zones no longer disable internal player swipes ([0087614](https://github.com/anddea/revanced-patches/commit/00876147f7cbbde8f0bbdd36c586911b868fe721))


### Features

* **Reddit:** Add support for a wider range of versions (up to 2025.10) ([af42d9b](https://github.com/anddea/revanced-patches/commit/af42d9b6df83b70468597776b495e33a4759210c))
* **YouTube - Swipe controls:** Add horizontal swipe for playback speed control ([bbbffc1](https://github.com/anddea/revanced-patches/commit/bbbffc10fa5caaaeb294929ef5bfada208e7ad00))
* **YouTube - Swipe controls:** Add seek video gesture ([4e27bdb](https://github.com/anddea/revanced-patches/commit/4e27bdbe4ac7ea7d087667c0d1a2eecbd738a5af))
* **YouTube - Swipe controls:** Swipe controls UI improvements ([81a656b](https://github.com/anddea/revanced-patches/commit/81a656bcdd31c2449bd2582f4237ab1e94619691))
* **YouTube Music - Navigation bar components:** Add `Replace Samples button` and `Replace Upgrade button` settings ([702c897](https://github.com/anddea/revanced-patches/commit/702c89724aaf9b15c1f2be24b114c1cbed2e2234))
* **YouTube Music:** Add `Spoof player parameter` patch ([d61fd07](https://github.com/anddea/revanced-patches/commit/d61fd079f44b0b6eb38db49819909ab6207d54aa))
* **YouTube Music:** Add support version `8.10.51` ([5ff2a6c](https://github.com/anddea/revanced-patches/commit/5ff2a6c4f166d0f2f55ad5a5807114a8356c5853))
* **YouTube:** Add `Change form factor`, remove `Change layout` patch ([f2fb3fe](https://github.com/anddea/revanced-patches/commit/f2fb3fe49e3c1281f5e9d0874e86926910340e0d))
* **YouTube:** Add support for a wider range of versions (up to 20.10) ([18509cd](https://github.com/anddea/revanced-patches/commit/18509cd85ddf9190d9c240baf8b758131462f71d))

# [3.5.0-dev.5](https://github.com/anddea/revanced-patches/compare/v3.5.0-dev.4...v3.5.0-dev.5) (2025-03-21)


### Bug Fixes

* **YouTube - Swipe controls:** Horizontal swipe zones no longer disable internal player swipes ([0087614](https://github.com/anddea/revanced-patches/commit/00876147f7cbbde8f0bbdd36c586911b868fe721))

# [3.5.0-dev.4](https://github.com/anddea/revanced-patches/compare/v3.5.0-dev.3...v3.5.0-dev.4) (2025-03-17)


### Features

* **YouTube - Swipe controls:** Swipe controls UI improvements ([81a656b](https://github.com/anddea/revanced-patches/commit/81a656bcdd31c2449bd2582f4237ab1e94619691))

# [3.5.0-dev.3](https://github.com/anddea/revanced-patches/compare/v3.5.0-dev.2...v3.5.0-dev.3) (2025-03-17)


### Features

* **Reddit:** Add support for a wider range of versions (up to 2025.10) ([af42d9b](https://github.com/anddea/revanced-patches/commit/af42d9b6df83b70468597776b495e33a4759210c))
* **YouTube Music - Navigation bar components:** Add `Replace Samples button` and `Replace Upgrade button` settings ([702c897](https://github.com/anddea/revanced-patches/commit/702c89724aaf9b15c1f2be24b114c1cbed2e2234))
* **YouTube Music:** Add `Spoof player parameter` patch ([d61fd07](https://github.com/anddea/revanced-patches/commit/d61fd079f44b0b6eb38db49819909ab6207d54aa))
* **YouTube Music:** Add support version `8.10.51` ([5ff2a6c](https://github.com/anddea/revanced-patches/commit/5ff2a6c4f166d0f2f55ad5a5807114a8356c5853))
* **YouTube:** Add `Change form factor`, remove `Change layout` patch ([f2fb3fe](https://github.com/anddea/revanced-patches/commit/f2fb3fe49e3c1281f5e9d0874e86926910340e0d))
* **YouTube:** Add support for a wider range of versions (up to 20.10) ([18509cd](https://github.com/anddea/revanced-patches/commit/18509cd85ddf9190d9c240baf8b758131462f71d))

# [3.5.0-dev.2](https://github.com/anddea/revanced-patches/compare/v3.5.0-dev.1...v3.5.0-dev.2) (2025-03-09)


### Features

* **YouTube - Swipe controls:** Add seek video gesture ([4e27bdb](https://github.com/anddea/revanced-patches/commit/4e27bdbe4ac7ea7d087667c0d1a2eecbd738a5af))

# [3.5.0-dev.1](https://github.com/anddea/revanced-patches/compare/v3.4.0...v3.5.0-dev.1) (2025-03-07)


### Features

* **YouTube - Swipe controls:** Add horizontal swipe for playback speed control ([bbbffc1](https://github.com/anddea/revanced-patches/commit/bbbffc10fa5caaaeb294929ef5bfada208e7ad00))

# [3.4.0](https://github.com/anddea/revanced-patches/compare/v3.3.0...v3.4.0) (2025-02-14)


### Bug Fixes

* **Reddit - Hide ads:** `View all comments` button hidden if comment ads are hidden ([f73d19f](https://github.com/anddea/revanced-patches/commit/f73d19fd84320d641f4b6e83cc3763336a07fa0a))
* **Reddit - Remove subreddit dialog:** Patch fails for Reddit 2025.05.0+ ([b2a5ef2](https://github.com/anddea/revanced-patches/commit/b2a5ef29e2d32f4518b2115427463f42a77f0b49))
* **YouTube - Change live ring click action:** Cannot play the playlist ([374a63f](https://github.com/anddea/revanced-patches/commit/374a63f3b24a86ade5e0696b8dc705a808208b8e))
* **YouTube - Change live ring click action:** Channel does not open when the live ring of Shorts live stream is clicked ([dd6baa4](https://github.com/anddea/revanced-patches/commit/dd6baa4a63a90cbd5bf3c2c43f241ad86763846d))
* **YouTube - Change live ring click action:** Sometimes the channel opens even if the live ring is not clicked. ([48b1c35](https://github.com/anddea/revanced-patches/commit/48b1c353c1215c03b6f83e59dc34a5d72c5bd5fe))
* **YouTube - Custom Shorts action buttons:** Exception is thrown when patching with Revancify ([fedf389](https://github.com/anddea/revanced-patches/commit/fedf389f642611193a6ecfe9e76071eca23a46d5))
* **YouTube - Hide ads:** New types of ads are shown ([a70684c](https://github.com/anddea/revanced-patches/commit/a70684caade3f66c92f4a758a074ead930769238))
* **YouTube - Hide ads:** New types of ads are shown ([da63932](https://github.com/anddea/revanced-patches/commit/da639323b6e3853d455634264c1494cf3ad20a42))
* **YouTube - Hide feed components:** `Hide category bar in feed` does not work on the Subscriptions tab ([86d8420](https://github.com/anddea/revanced-patches/commit/86d8420423859a5a2f8f6654fc089705bfe4e971))
* **YouTube - Hide feed components:** `Hide community posts in subscriptions` not working ([f986d4b](https://github.com/anddea/revanced-patches/commit/f986d4b83c6af2e3cf5bb7a25d745f708f408f3d))
* **YouTube - Hide feed components:** `Hide community posts` not working ([597c7d7](https://github.com/anddea/revanced-patches/commit/597c7d759baadc089cc0b4999ef17ef4cacf6aa4))
* **YouTube - Hide feed components:** `Hide Playables` not working ([664949a](https://github.com/anddea/revanced-patches/commit/664949a3397866adf6211a10b47fe7b2acfa1a62))
* **YouTube - Hide feed components:** Podcasts subpage is empty when  is on ([5265191](https://github.com/anddea/revanced-patches/commit/52651916fa098adc10c88f609bc9f91f3442d57d))
* **YouTube - Player components:** The `Show anyway` button in the search warning popup is hidden when `Hide info panels` is enabled ([4b3ad62](https://github.com/anddea/revanced-patches/commit/4b3ad6239ad9c47fafd4dcfb203052465019ffb7))
* **YouTube - Remove background playback restriction:** Play/Pause button not working in PiP mode ([2f35f59](https://github.com/anddea/revanced-patches/commit/2f35f594e2df00ebb749706998dacd8910ea437b))
* **YouTube - Remove background playback restriction:** Play/Pause button not working in PiP mode (Unpatched YouTube bug) ([2c3bf75](https://github.com/anddea/revanced-patches/commit/2c3bf759bd5bbb66eb0852a28b6ace13e8efcb6d))
* **YouTube - Seekbar components:** Prevent color preference crash on some devices ([fb3bff1](https://github.com/anddea/revanced-patches/commit/fb3bff12aef2e01590a3dda772d96c30b7ae9407))
* **YouTube - Settings:** All patches fail in some environments ([a25858a](https://github.com/anddea/revanced-patches/commit/a25858a83fbc68adc4974a45bba7f932984feab9))
* **YouTube - Shorts components:** When `Shorts repeat state` is `Autoplay`, HUD is hidden (YouTube 19.34+) ([c773a42](https://github.com/anddea/revanced-patches/commit/c773a42e24a608f9486a53ef1ccb6fd287f5e1a4))
* **YouTube - Snack bar components:** `Invert snack bar theme` setting does not work in YouTube 18.29.38 ([d3eb8eb](https://github.com/anddea/revanced-patches/commit/d3eb8eb1c3d90bace17a3cccf9344a7fe19ef230))
* **YouTube - Translations:** A patch exception is thrown when the `String resources to keep` option is empty ([9032a3f](https://github.com/anddea/revanced-patches/commit/9032a3ffe2822244c319a9d263bf17ba503ca37c))
* **YouTube Music - Dark theme:** Gradient is applied to the button of the action bar ([4f0cf0f](https://github.com/anddea/revanced-patches/commit/4f0cf0fc6b84ce1477bbaa1b14624086b58fe011))
* **YouTube Music - Dark theme:** Gradient layer overlaps ([2f90e68](https://github.com/anddea/revanced-patches/commit/2f90e68ee6d783187a4433612dc3f756cb7a5ab1))
* **YouTube Music - Flyout menu components:** `Hide Download menu` setting does not work ([d5b1ebe](https://github.com/anddea/revanced-patches/commit/d5b1ebef8046cd11e021184da7c28ad5ead0b906))
* **YouTube Music - Flyout menu components:** Flyout menu does not close when `Watch on YouTube` is clicked ([8cc0627](https://github.com/anddea/revanced-patches/commit/8cc06272382e23fb8cbe8b34c7f44a1fa3b82329))
* **YouTube Music - Hide ads:** New type of `Premium promotion popups` are shown ([9f3b068](https://github.com/anddea/revanced-patches/commit/9f3b068e6593a6df17740b717beb774166c60919))
* **YouTube Music - Hide ads:** Renewal banner or update banner disappears too late ([73f656f](https://github.com/anddea/revanced-patches/commit/73f656fae6230fbbdcc07c92b7a6a235fb3bb41b))
* **YouTube Music - Hide ads:** The `Hide fullscreen ads` setting does not fully hide fullscreen ads ([821e89e](https://github.com/anddea/revanced-patches/commit/821e89e41f58a44bb2e587e9d67ba125aee1c41f))
* **YouTube Music - Hide ads:** When the fullscreen ad is shown more than twice, the dialog does not close ([3356691](https://github.com/anddea/revanced-patches/commit/335669187fe62d70a8bb8270fc6119a8371daa43))
* **YouTube Music - Return YouTube Dislike:** Length of the separator is different in the new action bar ([e252fbf](https://github.com/anddea/revanced-patches/commit/e252fbfd404545c1496ee4aaabf93118711103c7))
* **YouTube Music - Settings:** ListPreference dialog always selects default value ([1d3cbd5](https://github.com/anddea/revanced-patches/commit/1d3cbd5dee79f44d4ed029b62389392da81c8a14))
* **YouTube Music - Spoof client:** Some users have a playback issue even if `Spoof client` is turned on (A/B testing) ([25273cb](https://github.com/anddea/revanced-patches/commit/25273cb98f33544a4109d96c3e4f04f265cf839a))
* **YouTube Music - Spoof client:** When the default client is `Android Music`, playback speed menu does not open ([bd4a2ec](https://github.com/anddea/revanced-patches/commit/bd4a2ec0fc8f072bda98735254bcf0be3e62e508))
* **YouTube:** Playback speed sometimes changes to 1.0x in PiP mode (unpatched YouTube bug) ([291c529](https://github.com/anddea/revanced-patches/commit/291c52920f4df7cec7c9fd6de8776ed096df2dd3))


### Features

* **Reddit:** Restrict support version to `2025.05.1` ([f0fe391](https://github.com/anddea/revanced-patches/commit/f0fe39198b13246c57ee467c9d990535510569cf))
* **Universal:** Add `Spoof Wi-Fi connection` patch ([62a3fd7](https://github.com/anddea/revanced-patches/commit/62a3fd7ef9fc45a45d09c6bcc6f54482cc8fc9e0))
* **YouTube - Change start page:** Add more start pages ([b138dc3](https://github.com/anddea/revanced-patches/commit/b138dc336b0d6e6b390568a57f4d6410c673e070))
* **YouTube - Custom branding icon:** Replace `Xisr Holiday` icon with `Xisr Special` icon ([#952](https://github.com/anddea/revanced-patches/issues/952)) ([077bc52](https://github.com/anddea/revanced-patches/commit/077bc525d7c1f556c2ad41d5494c750df3e7a1cd))
* **YouTube - Hide action buttons:** Add `Hide action button by index` setting ([f6b350f](https://github.com/anddea/revanced-patches/commit/f6b350f91f0b79aa5d892f72ee1ed2e45f36ad2e))
* **YouTube - Hide ads:** Add `Hide end screen store banner` setting ([177abbc](https://github.com/anddea/revanced-patches/commit/177abbc6908558adbf9c9c205dfd91da35a54578))
* **YouTube - Hide feed flyout menu:** Add `Feed flyout menu filter type` setting ([5862325](https://github.com/anddea/revanced-patches/commit/58623251af7f6152f1ffde3b00af261c67e19f98))
* **YouTube - Hide layout components:** Add `Account menu filter type` setting ([e99529a](https://github.com/anddea/revanced-patches/commit/e99529a8a1063800ce957b03797971b0084e5d61))
* **YouTube - Seekbar components:** Add a color indicator and a color picker to improve color settings ([bd0aa09](https://github.com/anddea/revanced-patches/commit/bd0aa09ce0f0bace411122544c5565ff86e27f58))
* **YouTube - Seekbar components:** Add option to use custom seekbar accent color ([bf2a9bd](https://github.com/anddea/revanced-patches/commit/bf2a9bd802cadf264d9b8e8fc97cc8adb6c468b7))
* **YouTube - Seekbar components:** Enhance color picker responsiveness and usability ([992fd92](https://github.com/anddea/revanced-patches/commit/992fd926acc77198e07651d9ab317d1b450fab53))
* **YouTube - Snack bar components:** Add patch option `Apply corner radius to playlist bottom bar` ([906ebea](https://github.com/anddea/revanced-patches/commit/906ebea43e1244a739cbef0ab5856b91e6bba2e8))
* **YouTube - SponsorBlock:** Add a color picker to customize segment colors ([5c2ced9](https://github.com/anddea/revanced-patches/commit/5c2ced964168185da8303c529135aed5d2a5c3d0))
* **YouTube - SponsorBlock:** Display skip segment button when player controls are shown ([bccbdda](https://github.com/anddea/revanced-patches/commit/bccbddaba32b49b7fdd4dd372d6d0e24077dc333))
* **YouTube Music - Change start page:** Add more start pages ([193293a](https://github.com/anddea/revanced-patches/commit/193293a25661821e4ad8724fd3e2b595364152a8))
* **YouTube Music - Flyout menu components:** Add `Hide Not interested menu` setting ([17793e5](https://github.com/anddea/revanced-patches/commit/17793e51d8f82ddf884ef165fd9c487af446db28))
* **YouTube Music - Hide action bar components:** Add `Hide Song / Video button` setting (YouTube Music 7.33.51+) ([34d5631](https://github.com/anddea/revanced-patches/commit/34d56314c03a29e9de2e2c988bf5163ab0a19abf))
* **YouTube Music - Hide action bar components:** Add support for `Override Download action button` setting & add `Change action bar position` setting (YouTube Music 7.25.53+) ([6c36d97](https://github.com/anddea/revanced-patches/commit/6c36d97ac7e060d3746188685977c92574c1bf04))
* **YouTube Music - Player components:** Add `Change seekbar position` and `Enable thick seekbar` settings (YouTube Music 7.29.51+) ([f8a3a95](https://github.com/anddea/revanced-patches/commit/f8a3a95a10bb549202453a386d9c46a2c073aa2d))
* **YouTube Music - Player components:** Add `Player background primary color` and `Player background secondary color` settings ([37131e0](https://github.com/anddea/revanced-patches/commit/37131e091ecabec6acbb1a2098566dfd8faa65f0))
* **YouTube Music - Spoof app version:** Remove the version that is no longer valid ([da3bbb1](https://github.com/anddea/revanced-patches/commit/da3bbb1638dc2afd06403a37d30b0f9da7a6d645))
* **YouTube Music - Spoof client:** Add support for latest versions, Remove 'Spoof streaming data' patch ([295d940](https://github.com/anddea/revanced-patches/commit/295d940eb96a4de59bf655723ecad7d047db4dfa))
* **YouTube Music:** Add `Watch history` patch ([30ab671](https://github.com/anddea/revanced-patches/commit/30ab67162b92b8ff2fe3cc50fc43c99e1ce669e4))
* **YouTube Music:** Add support version `8.05.50` ([db053e4](https://github.com/anddea/revanced-patches/commit/db053e45a4302148b83ae73cea6e123ca5461db6))
* **YouTube Music:** Change the latest supported version from `8.05.50` to `8.05.51` ([fad4b3b](https://github.com/anddea/revanced-patches/commit/fad4b3b01cac3b928d533d637b3d7c065073803a))
* **YouTube:** Add `Disable resuming Miniplayer on startup` patch ([69b67a0](https://github.com/anddea/revanced-patches/commit/69b67a0b2b71cd819a9f5d86e2b39f1546189a9c))
* **YouTube:** Add `Hide accessibility controls dialog` patch ([0bbc0bf](https://github.com/anddea/revanced-patches/commit/0bbc0bf5f443bf83d2c100f8883385bc3a225483))
* **YouTube:** Add support for a wider range of versions (up to 20.06) ([2d30ae1](https://github.com/anddea/revanced-patches/commit/2d30ae1b20f7cec9c601e4c0a795b8b10654e9bd))

# [3.4.0-dev.9](https://github.com/anddea/revanced-patches/compare/v3.4.0-dev.8...v3.4.0-dev.9) (2025-02-13)


### Bug Fixes

* **YouTube - Player components:** The `Show anyway` button in the search warning popup is hidden when `Hide info panels` is enabled ([4b3ad62](https://github.com/anddea/revanced-patches/commit/4b3ad6239ad9c47fafd4dcfb203052465019ffb7))
* **YouTube - Translations:** A patch exception is thrown when the `String resources to keep` option is empty ([9032a3f](https://github.com/anddea/revanced-patches/commit/9032a3ffe2822244c319a9d263bf17ba503ca37c))
* **YouTube Music - Return YouTube Dislike:** Length of the separator is different in the new action bar ([e252fbf](https://github.com/anddea/revanced-patches/commit/e252fbfd404545c1496ee4aaabf93118711103c7))


### Features

* **YouTube Music:** Change the latest supported version from `8.05.50` to `8.05.51` ([fad4b3b](https://github.com/anddea/revanced-patches/commit/fad4b3b01cac3b928d533d637b3d7c065073803a))

# [3.4.0-dev.8](https://github.com/anddea/revanced-patches/compare/v3.4.0-dev.7...v3.4.0-dev.8) (2025-02-11)


### Bug Fixes

* **YouTube - Custom Shorts action buttons:** Exception is thrown when patching with Revancify ([fedf389](https://github.com/anddea/revanced-patches/commit/fedf389f642611193a6ecfe9e76071eca23a46d5))
* **YouTube - Hide ads:** New types of ads are shown ([a70684c](https://github.com/anddea/revanced-patches/commit/a70684caade3f66c92f4a758a074ead930769238))
* **YouTube - Remove background playback restriction:** Play/Pause button not working in PiP mode (Unpatched YouTube bug) ([2c3bf75](https://github.com/anddea/revanced-patches/commit/2c3bf759bd5bbb66eb0852a28b6ace13e8efcb6d))
* **YouTube - Shorts components:** When `Shorts repeat state` is `Autoplay`, HUD is hidden (YouTube 19.34+) ([c773a42](https://github.com/anddea/revanced-patches/commit/c773a42e24a608f9486a53ef1ccb6fd287f5e1a4))
* **YouTube Music - Flyout menu components:** `Hide Download menu` setting does not work ([d5b1ebe](https://github.com/anddea/revanced-patches/commit/d5b1ebef8046cd11e021184da7c28ad5ead0b906))
* **YouTube Music - Flyout menu components:** Flyout menu does not close when `Watch on YouTube` is clicked ([8cc0627](https://github.com/anddea/revanced-patches/commit/8cc06272382e23fb8cbe8b34c7f44a1fa3b82329))
* **YouTube Music - Hide ads:** New type of `Premium promotion popups` are shown ([9f3b068](https://github.com/anddea/revanced-patches/commit/9f3b068e6593a6df17740b717beb774166c60919))
* **YouTube Music - Hide ads:** The `Hide fullscreen ads` setting does not fully hide fullscreen ads ([821e89e](https://github.com/anddea/revanced-patches/commit/821e89e41f58a44bb2e587e9d67ba125aee1c41f))
* **YouTube Music - Hide ads:** When the fullscreen ad is shown more than twice, the dialog does not close ([3356691](https://github.com/anddea/revanced-patches/commit/335669187fe62d70a8bb8270fc6119a8371daa43))
* **YouTube Music - Spoof client:** Some users have a playback issue even if `Spoof client` is turned on (A/B testing) ([25273cb](https://github.com/anddea/revanced-patches/commit/25273cb98f33544a4109d96c3e4f04f265cf839a))
* **YouTube Music - Spoof client:** When the default client is `Android Music`, playback speed menu does not open ([bd4a2ec](https://github.com/anddea/revanced-patches/commit/bd4a2ec0fc8f072bda98735254bcf0be3e62e508))


### Features

* **Reddit:** Restrict support version to `2025.05.1` ([f0fe391](https://github.com/anddea/revanced-patches/commit/f0fe39198b13246c57ee467c9d990535510569cf))
* **YouTube Music - Flyout menu components:** Add `Hide Not interested menu` setting ([17793e5](https://github.com/anddea/revanced-patches/commit/17793e51d8f82ddf884ef165fd9c487af446db28))
* **YouTube Music - Hide action bar components:** Add `Hide Song / Video button` setting (YouTube Music 7.33.51+) ([34d5631](https://github.com/anddea/revanced-patches/commit/34d56314c03a29e9de2e2c988bf5163ab0a19abf))
* **YouTube Music - Hide action bar components:** Add support for `Override Download action button` setting & add `Change action bar position` setting (YouTube Music 7.25.53+) ([6c36d97](https://github.com/anddea/revanced-patches/commit/6c36d97ac7e060d3746188685977c92574c1bf04))
* **YouTube Music - Player components:** Add `Change seekbar position` and `Enable thick seekbar` settings (YouTube Music 7.29.51+) ([f8a3a95](https://github.com/anddea/revanced-patches/commit/f8a3a95a10bb549202453a386d9c46a2c073aa2d))
* **YouTube Music - Player components:** Add `Player background primary color` and `Player background secondary color` settings ([37131e0](https://github.com/anddea/revanced-patches/commit/37131e091ecabec6acbb1a2098566dfd8faa65f0))
* **YouTube:** Add `Disable resuming Miniplayer on startup` patch ([69b67a0](https://github.com/anddea/revanced-patches/commit/69b67a0b2b71cd819a9f5d86e2b39f1546189a9c))

# [3.4.0-dev.7](https://github.com/anddea/revanced-patches/compare/v3.4.0-dev.6...v3.4.0-dev.7) (2025-02-09)


### Features

* **YouTube - SponsorBlock:** Display skip segment button when player controls are shown ([bccbdda](https://github.com/anddea/revanced-patches/commit/bccbddaba32b49b7fdd4dd372d6d0e24077dc333))

# [3.4.0-dev.6](https://github.com/anddea/revanced-patches/compare/v3.4.0-dev.5...v3.4.0-dev.6) (2025-02-09)


### Features

* **YouTube - SponsorBlock:** Add a color picker to customize segment colors ([5c2ced9](https://github.com/anddea/revanced-patches/commit/5c2ced964168185da8303c529135aed5d2a5c3d0))

# [3.4.0-dev.5](https://github.com/anddea/revanced-patches/compare/v3.4.0-dev.4...v3.4.0-dev.5) (2025-02-08)


### Bug Fixes

* **Reddit - Hide ads:** `View all comments` button hidden if comment ads are hidden ([f73d19f](https://github.com/anddea/revanced-patches/commit/f73d19fd84320d641f4b6e83cc3763336a07fa0a))
* **Reddit - Remove subreddit dialog:** Patch fails for Reddit 2025.05.0+ ([b2a5ef2](https://github.com/anddea/revanced-patches/commit/b2a5ef29e2d32f4518b2115427463f42a77f0b49))
* **YouTube - Hide feed components:** `Hide community posts` not working ([597c7d7](https://github.com/anddea/revanced-patches/commit/597c7d759baadc089cc0b4999ef17ef4cacf6aa4))
* **YouTube - Remove background playback restriction:** Play/Pause button not working in PiP mode ([2f35f59](https://github.com/anddea/revanced-patches/commit/2f35f594e2df00ebb749706998dacd8910ea437b))
* **YouTube - Snack bar components:** `Invert snack bar theme` setting does not work in YouTube 18.29.38 ([d3eb8eb](https://github.com/anddea/revanced-patches/commit/d3eb8eb1c3d90bace17a3cccf9344a7fe19ef230))
* **YouTube Music - Dark theme:** Gradient is applied to the button of the action bar ([4f0cf0f](https://github.com/anddea/revanced-patches/commit/4f0cf0fc6b84ce1477bbaa1b14624086b58fe011))
* **YouTube:** Playback speed sometimes changes to 1.0x in PiP mode (unpatched YouTube bug) ([291c529](https://github.com/anddea/revanced-patches/commit/291c52920f4df7cec7c9fd6de8776ed096df2dd3))


### Features

* **YouTube - Hide action buttons:** Add `Hide action button by index` setting ([f6b350f](https://github.com/anddea/revanced-patches/commit/f6b350f91f0b79aa5d892f72ee1ed2e45f36ad2e))
* **YouTube Music:** Add support version `8.05.50` ([db053e4](https://github.com/anddea/revanced-patches/commit/db053e45a4302148b83ae73cea6e123ca5461db6))
* **YouTube:** Add support for a wider range of versions (up to 20.06) ([2d30ae1](https://github.com/anddea/revanced-patches/commit/2d30ae1b20f7cec9c601e4c0a795b8b10654e9bd))

# [3.4.0-dev.4](https://github.com/anddea/revanced-patches/compare/v3.4.0-dev.3...v3.4.0-dev.4) (2025-02-03)


### Bug Fixes

* **YouTube - Change live ring click action:** Cannot play the playlist ([374a63f](https://github.com/anddea/revanced-patches/commit/374a63f3b24a86ade5e0696b8dc705a808208b8e))
* **YouTube - Hide feed components:** `Hide category bar in feed` does not work on the Subscriptions tab ([86d8420](https://github.com/anddea/revanced-patches/commit/86d8420423859a5a2f8f6654fc089705bfe4e971))
* **YouTube Music - Hide ads:** Renewal banner or update banner disappears too late ([73f656f](https://github.com/anddea/revanced-patches/commit/73f656fae6230fbbdcc07c92b7a6a235fb3bb41b))


### Features

* **Universal:** Add `Spoof Wi-Fi connection` patch ([62a3fd7](https://github.com/anddea/revanced-patches/commit/62a3fd7ef9fc45a45d09c6bcc6f54482cc8fc9e0))
* **YouTube - Seekbar components:** Enhance color picker responsiveness and usability ([992fd92](https://github.com/anddea/revanced-patches/commit/992fd926acc77198e07651d9ab317d1b450fab53))
* **YouTube - Snack bar components:** Add patch option `Apply corner radius to playlist bottom bar` ([906ebea](https://github.com/anddea/revanced-patches/commit/906ebea43e1244a739cbef0ab5856b91e6bba2e8))
* **YouTube Music:** Add `Watch history` patch ([30ab671](https://github.com/anddea/revanced-patches/commit/30ab67162b92b8ff2fe3cc50fc43c99e1ce669e4))
* **YouTube:** Add `Hide accessibility controls dialog` patch ([0bbc0bf](https://github.com/anddea/revanced-patches/commit/0bbc0bf5f443bf83d2c100f8883385bc3a225483))

# [3.4.0-dev.3](https://github.com/anddea/revanced-patches/compare/v3.4.0-dev.2...v3.4.0-dev.3) (2025-01-31)


### Bug Fixes

* **YouTube - Seekbar components:** Prevent color preference crash on some devices ([fb3bff1](https://github.com/anddea/revanced-patches/commit/fb3bff12aef2e01590a3dda772d96c30b7ae9407))

# [3.4.0-dev.2](https://github.com/anddea/revanced-patches/compare/v3.4.0-dev.1...v3.4.0-dev.2) (2025-01-31)


### Features

* **YouTube - Seekbar components:** Add a color indicator and a color picker to improve color settings ([bd0aa09](https://github.com/anddea/revanced-patches/commit/bd0aa09ce0f0bace411122544c5565ff86e27f58))

# [3.4.0-dev.1](https://github.com/anddea/revanced-patches/compare/v3.3.0...v3.4.0-dev.1) (2025-01-30)


### Bug Fixes

* **YouTube - Change live ring click action:** Channel does not open when the live ring of Shorts live stream is clicked ([dd6baa4](https://github.com/anddea/revanced-patches/commit/dd6baa4a63a90cbd5bf3c2c43f241ad86763846d))
* **YouTube - Change live ring click action:** Sometimes the channel opens even if the live ring is not clicked. ([48b1c35](https://github.com/anddea/revanced-patches/commit/48b1c353c1215c03b6f83e59dc34a5d72c5bd5fe))
* **YouTube - Hide ads:** New types of ads are shown ([da63932](https://github.com/anddea/revanced-patches/commit/da639323b6e3853d455634264c1494cf3ad20a42))
* **YouTube - Hide feed components:** `Hide community posts in subscriptions` not working ([f986d4b](https://github.com/anddea/revanced-patches/commit/f986d4b83c6af2e3cf5bb7a25d745f708f408f3d))
* **YouTube - Hide feed components:** `Hide Playables` not working ([664949a](https://github.com/anddea/revanced-patches/commit/664949a3397866adf6211a10b47fe7b2acfa1a62))
* **YouTube - Hide feed components:** Podcasts subpage is empty when  is on ([5265191](https://github.com/anddea/revanced-patches/commit/52651916fa098adc10c88f609bc9f91f3442d57d))
* **YouTube - Settings:** All patches fail in some environments ([a25858a](https://github.com/anddea/revanced-patches/commit/a25858a83fbc68adc4974a45bba7f932984feab9))
* **YouTube Music - Dark theme:** Gradient layer overlaps ([2f90e68](https://github.com/anddea/revanced-patches/commit/2f90e68ee6d783187a4433612dc3f756cb7a5ab1))
* **YouTube Music - Settings:** ListPreference dialog always selects default value ([1d3cbd5](https://github.com/anddea/revanced-patches/commit/1d3cbd5dee79f44d4ed029b62389392da81c8a14))


### Features

* **YouTube - Change start page:** Add more start pages ([b138dc3](https://github.com/anddea/revanced-patches/commit/b138dc336b0d6e6b390568a57f4d6410c673e070))
* **YouTube - Custom branding icon:** Replace `Xisr Holiday` icon with `Xisr Special` icon ([#952](https://github.com/anddea/revanced-patches/issues/952)) ([077bc52](https://github.com/anddea/revanced-patches/commit/077bc525d7c1f556c2ad41d5494c750df3e7a1cd))
* **YouTube - Hide ads:** Add `Hide end screen store banner` setting ([177abbc](https://github.com/anddea/revanced-patches/commit/177abbc6908558adbf9c9c205dfd91da35a54578))
* **YouTube - Hide feed flyout menu:** Add `Feed flyout menu filter type` setting ([5862325](https://github.com/anddea/revanced-patches/commit/58623251af7f6152f1ffde3b00af261c67e19f98))
* **YouTube - Hide layout components:** Add `Account menu filter type` setting ([e99529a](https://github.com/anddea/revanced-patches/commit/e99529a8a1063800ce957b03797971b0084e5d61))
* **YouTube - Seekbar components:** Add option to use custom seekbar accent color ([bf2a9bd](https://github.com/anddea/revanced-patches/commit/bf2a9bd802cadf264d9b8e8fc97cc8adb6c468b7))
* **YouTube Music - Change start page:** Add more start pages ([193293a](https://github.com/anddea/revanced-patches/commit/193293a25661821e4ad8724fd3e2b595364152a8))
* **YouTube Music - Spoof app version:** Remove the version that is no longer valid ([da3bbb1](https://github.com/anddea/revanced-patches/commit/da3bbb1638dc2afd06403a37d30b0f9da7a6d645))
* **YouTube Music - Spoof client:** Add support for latest versions, Remove 'Spoof streaming data' patch ([295d940](https://github.com/anddea/revanced-patches/commit/295d940eb96a4de59bf655723ecad7d047db4dfa))

# [3.3.0](https://github.com/anddea/revanced-patches/compare/v3.2.0...v3.3.0) (2025-01-24)


### Bug Fixes

* **Reddit - Remove subreddit dialog:** Navigation bar is not visible when `Remove notification suggestion dialog` setting is turned on (Reddit 2025.02+) ([c5921f7](https://github.com/anddea/revanced-patches/commit/c5921f7f1ccce43b605bd8ccdaaca496e74b8288))
* **YouTube - Change live ring click action:** Clicking on the timestamp in the comments opens the channel ([0556938](https://github.com/anddea/revanced-patches/commit/0556938caa3bfd5dd335da46f7801232b84184ad))
* **YouTube - Fullscreen components:** Fullscreen layout refreshes multiple times when `Quick actions top margin` is set ([37ab4e3](https://github.com/anddea/revanced-patches/commit/37ab4e3767309bf4d04279891d3cf28f57b5517b))
* **YouTube - Hide feed components:** `Hide carousel shelf` hides the contents of `Courses` ([92261c3](https://github.com/anddea/revanced-patches/commit/92261c39bf70a0938d3d2417596c318d32d36527))
* **YouTube - Overlay Buttons:** When the patch option `Bottom margin` is 0, all player bottom buttons are hidden ([d3bbcd1](https://github.com/anddea/revanced-patches/commit/d3bbcd1d86cdaf6900237835dffdd5c48aaf614a))
* **YouTube - Theme:** Splash screen color attribute not specified in YouTube 19.44.39 ([c24877f](https://github.com/anddea/revanced-patches/commit/c24877ffc3abe1606f2710d6c5886906bcfcb89a))
* **YouTube - Visual preferences icons:** Icon is not shown properly when patch option is set to `Custom branding icon` ([838f9e7](https://github.com/anddea/revanced-patches/commit/838f9e7f9f8982087225425aa391f9586caf7c10))
* **YouTube Music - Change start page:** Start page not changing in YT Music 8.02.53+ ([020b1b5](https://github.com/anddea/revanced-patches/commit/020b1b578db385c415eff2cd29a585f13c7640a3))
* **YouTube Music - Dark theme:** Gradient not applied to playlist header background ([e5f4a98](https://github.com/anddea/revanced-patches/commit/e5f4a98d6e1d885fa621151ec81f7cc71a01ea76))
* **YouTube Music - Disable music video in album:** App crashes on Android 5 / 6 devices ([353c0bf](https://github.com/anddea/revanced-patches/commit/353c0bf1ec0c9f556d55a24ed8dc9f45199fb9ba))
* **YouTube:** Unable to access `Autoplay next video` setting ([e775df3](https://github.com/anddea/revanced-patches/commit/e775df322e9428a51ac01940c37fccb4988237b0))


### Features

* **Reddit:** Add support for latest versions ([44952e0](https://github.com/anddea/revanced-patches/commit/44952e0d710c13688923ea04770c2542a23ff0bc))
* **YouTube - Overlay buttons:** Allow setting patch options `Bottom margin` and `Wider between-buttons space` for YouTube 19.17+ ([ca30692](https://github.com/anddea/revanced-patches/commit/ca3069227733ab778bdab86649f9f40f1c7d9a54))
* **YouTube - Settings:** Add `RVX language` setting ([c61d294](https://github.com/anddea/revanced-patches/commit/c61d294ba2b1fd5616e8ca12cc63ccb5bf5b5e85))
* **YouTube - Settings:** Group related elements in search results ([0a7e761](https://github.com/anddea/revanced-patches/commit/0a7e761d9791e9d55d9180b0ef8dd813ea909006))
* **YouTube - Shorts components:** Add `Open Shorts in regular player` setting ([38a9323](https://github.com/anddea/revanced-patches/commit/38a932336429594839aad4305b909cc5b24577fe))
* **YouTube - Spoof streaming data:** Add `VR default audio stream language` setting ([3d860ff](https://github.com/anddea/revanced-patches/commit/3d860ff5b224d862f9d4ca8235447fc2352b6cf2))
* **YouTube Music - Navigation bar components:** Add `Enable custom navigation bar color` setting, remove `Set navigation bar to black` setting ([a447858](https://github.com/anddea/revanced-patches/commit/a447858d74c4bc1770885787b83664ebcfe52057))
* **YouTube Music:** Add support version `8.02.53` ([668f799](https://github.com/anddea/revanced-patches/commit/668f799721652dedc5077548856eefc6751e3edf))
* **YouTube:** Add `Snack bar components` patch ([7635cc3](https://github.com/anddea/revanced-patches/commit/7635cc3f63ca1b97baa165098b760a3f3714476f))


### Performance Improvements

* **YouTube:** Use KMP to search Shorts video id ([4447e51](https://github.com/anddea/revanced-patches/commit/4447e51e146254a8fef04c0c1b84c2f3785eb747))

# [3.3.0-dev.3](https://github.com/anddea/revanced-patches/compare/v3.3.0-dev.2...v3.3.0-dev.3) (2025-01-23)


### Features

* **YouTube - Settings:** Group related elements in search results ([0a7e761](https://github.com/anddea/revanced-patches/commit/0a7e761d9791e9d55d9180b0ef8dd813ea909006))

# [3.3.0-dev.2](https://github.com/anddea/revanced-patches/compare/v3.3.0-dev.1...v3.3.0-dev.2) (2025-01-22)


### Bug Fixes

* **Reddit - Remove subreddit dialog:** Navigation bar is not visible when `Remove notification suggestion dialog` setting is turned on (Reddit 2025.02+) ([c5921f7](https://github.com/anddea/revanced-patches/commit/c5921f7f1ccce43b605bd8ccdaaca496e74b8288))
* **YouTube - Change live ring click action:** Clicking on the timestamp in the comments opens the channel ([0556938](https://github.com/anddea/revanced-patches/commit/0556938caa3bfd5dd335da46f7801232b84184ad))
* **YouTube - Overlay Buttons:** When the patch option `Bottom margin` is 0, all player bottom buttons are hidden ([d3bbcd1](https://github.com/anddea/revanced-patches/commit/d3bbcd1d86cdaf6900237835dffdd5c48aaf614a))
* **YouTube - Theme:** Splash screen color attribute not specified in YouTube 19.44.39 ([c24877f](https://github.com/anddea/revanced-patches/commit/c24877ffc3abe1606f2710d6c5886906bcfcb89a))
* **YouTube - Visual preferences icons:** Icon is not shown properly when patch option is set to `Custom branding icon` ([838f9e7](https://github.com/anddea/revanced-patches/commit/838f9e7f9f8982087225425aa391f9586caf7c10))
* **YouTube Music - Change start page:** Start page not changing in YT Music 8.02.53+ ([020b1b5](https://github.com/anddea/revanced-patches/commit/020b1b578db385c415eff2cd29a585f13c7640a3))


### Features

* **YouTube - Overlay buttons:** Allow setting patch options `Bottom margin` and `Wider between-buttons space` for YouTube 19.17+ ([ca30692](https://github.com/anddea/revanced-patches/commit/ca3069227733ab778bdab86649f9f40f1c7d9a54))
* **YouTube - Settings:** Add `RVX language` setting ([c61d294](https://github.com/anddea/revanced-patches/commit/c61d294ba2b1fd5616e8ca12cc63ccb5bf5b5e85))
* **YouTube - Shorts components:** Add `Open Shorts in regular player` setting ([38a9323](https://github.com/anddea/revanced-patches/commit/38a932336429594839aad4305b909cc5b24577fe))
* **YouTube - Spoof streaming data:** Add `VR default audio stream language` setting ([3d860ff](https://github.com/anddea/revanced-patches/commit/3d860ff5b224d862f9d4ca8235447fc2352b6cf2))
* **YouTube Music - Navigation bar components:** Add `Enable custom navigation bar color` setting, remove `Set navigation bar to black` setting ([a447858](https://github.com/anddea/revanced-patches/commit/a447858d74c4bc1770885787b83664ebcfe52057))
* **YouTube Music:** Add support version `8.02.53` ([668f799](https://github.com/anddea/revanced-patches/commit/668f799721652dedc5077548856eefc6751e3edf))
* **YouTube:** Add `Snack bar components` patch ([7635cc3](https://github.com/anddea/revanced-patches/commit/7635cc3f63ca1b97baa165098b760a3f3714476f))


### Performance Improvements

* **YouTube:** Use KMP to search Shorts video id ([4447e51](https://github.com/anddea/revanced-patches/commit/4447e51e146254a8fef04c0c1b84c2f3785eb747))

# [3.3.0-dev.1](https://github.com/anddea/revanced-patches/compare/v3.2.0...v3.3.0-dev.1) (2025-01-16)


### Bug Fixes

* **YouTube - Fullscreen components:** Fullscreen layout refreshes multiple times when `Quick actions top margin` is set ([37ab4e3](https://github.com/anddea/revanced-patches/commit/37ab4e3767309bf4d04279891d3cf28f57b5517b))
* **YouTube - Hide feed components:** `Hide carousel shelf` hides the contents of `Courses` ([92261c3](https://github.com/anddea/revanced-patches/commit/92261c39bf70a0938d3d2417596c318d32d36527))
* **YouTube Music - Dark theme:** Gradient not applied to playlist header background ([e5f4a98](https://github.com/anddea/revanced-patches/commit/e5f4a98d6e1d885fa621151ec81f7cc71a01ea76))
* **YouTube Music - Disable music video in album:** App crashes on Android 5 / 6 devices ([353c0bf](https://github.com/anddea/revanced-patches/commit/353c0bf1ec0c9f556d55a24ed8dc9f45199fb9ba))
* **YouTube:** Unable to access `Autoplay next video` setting ([e775df3](https://github.com/anddea/revanced-patches/commit/e775df322e9428a51ac01940c37fccb4988237b0))


### Features

* **Reddit:** Add support for latest versions ([44952e0](https://github.com/anddea/revanced-patches/commit/44952e0d710c13688923ea04770c2542a23ff0bc))

# [3.2.0](https://github.com/anddea/revanced-patches/compare/v3.1.0...v3.2.0) (2025-01-14)


### Bug Fixes

* **YouTube - Custom branding icon:**  Restrict `Change splash icons` patch option to YouTube 19.16.39 and below ([65f8dae](https://github.com/anddea/revanced-patches/commit/65f8daeb2b69b916dbd358fd70315385f95550a6))
* **YouTube - Disable haptic feedback:** `Disable seek haptic feedback` doesn't work ([9039b45](https://github.com/anddea/revanced-patches/commit/9039b45f1f557128b9eb17a8030819e9c507255b))
* **YouTube - Overlay buttons:** Restrict `Bottom margin` and `Wider between-buttons space` patch options to YouTube 19.16.39 and below ([93250cc](https://github.com/anddea/revanced-patches/commit/93250cc3cecdfab84468a8a4860d3fb13e94b75f))
* **YouTube - Spoof streaming data:** Enhanced bitrate not available on `Android VR`, `Android TV` ([07614ad](https://github.com/anddea/revanced-patches/commit/07614ad93f18f5631ff86bb1893003ec5282e4f5))
* **YouTube Music - Custom header:** Not working on YouTube Music 7.25.53 ([a7c7d36](https://github.com/anddea/revanced-patches/commit/a7c7d364628bf917cfe5a3f4ce8fe98f987b48be))
* **YouTube Music - Player components:** `Restore old comments popup panels` not working on YouTube Music 7.25.53 ([2ce0bc4](https://github.com/anddea/revanced-patches/commit/2ce0bc42e88699f4f1043d87b723d5956bf83fc2))


### Features

* **YouTube - Change start page:** Add more start page options ([34070ef](https://github.com/anddea/revanced-patches/commit/34070efae41ec13bb0a435ad22011238998d1261))
* **YouTube - Custom branding icon:** Add `Squid Game` icon ([e943124](https://github.com/anddea/revanced-patches/commit/e9431241c762bee6127cc26abcbbe24f82088304))
* **YouTube - Fullscreen components:** Remove `Force fullscreen` setting, add `Enter fullscreen mode` and `Exit fullscreen mode` settings ([155f223](https://github.com/anddea/revanced-patches/commit/155f2233222cc92a9d1315c9a3e036ecc613c12c))
* **YouTube - Seekbar components:** Add `Gradient seekbar colors` and `Gradient seekbar bounds` settings (for YouTube 19.25+) ([2a7b022](https://github.com/anddea/revanced-patches/commit/2a7b02267234b64d8983dd1b5525143a009aa566))
* **YouTube - Shorts components:** Add `Playback speed` option to custom actions ([4c50517](https://github.com/anddea/revanced-patches/commit/4c50517693735078ff8aefe58b918e5240f2edb4))
* **YouTube - Spoof streaming data:** Remove `Use Android clients only` setting, restore `Force iOS AVC` setting ([23b886c](https://github.com/anddea/revanced-patches/commit/23b886c3345fe87527b02fbdca5d774ee5d476f0))
* **YouTube - Swipe controls:** Add `Disable swipe to enter fullscreen mode` & `Disable swipe to exit fullscreen mode` settings ([5b164e1](https://github.com/anddea/revanced-patches/commit/5b164e113d405f547f6767d5df84c192a1c55838))
* **YouTube & YouTube Music - Settings:** Allow to export API key for `Return YouTube Username` (Caution: Do not share with others) ([e86ae68](https://github.com/anddea/revanced-patches/commit/e86ae68198b0ff10f940b6a084839aabdad29271))
* **YouTube Music - Disable music video in album:** Remove `Dismiss queue` options ([5d8ce8e](https://github.com/anddea/revanced-patches/commit/5d8ce8eb08fc4fa62fd3f7175b345d5a105de993))
* **YouTube Music:** Add `Dark theme` patch, remove `Amoled` patch ([097845b](https://github.com/anddea/revanced-patches/commit/097845b3e6acabcaaf886adf6a34c6dce6798681))
* **YouTube Music:** Add `Disable music video in album` patch ([4cfe879](https://github.com/anddea/revanced-patches/commit/4cfe87913338620873a01010a6c03f9e0af2c86c))

# [3.2.0-dev.2](https://github.com/anddea/revanced-patches/compare/v3.2.0-dev.1...v3.2.0-dev.2) (2025-01-10)


### Bug Fixes

* **YouTube - Spoof streaming data:** Enhanced bitrate not available on `Android VR`, `Android TV` ([07614ad](https://github.com/anddea/revanced-patches/commit/07614ad93f18f5631ff86bb1893003ec5282e4f5))
* **YouTube Music - Player components:** `Restore old comments popup panels` not working on YouTube Music 7.25.53 ([2ce0bc4](https://github.com/anddea/revanced-patches/commit/2ce0bc42e88699f4f1043d87b723d5956bf83fc2))


### Features

* **YouTube - Seekbar components:** Add `Gradient seekbar colors` and `Gradient seekbar bounds` settings (for YouTube 19.25+) ([2a7b022](https://github.com/anddea/revanced-patches/commit/2a7b02267234b64d8983dd1b5525143a009aa566))
* **YouTube - Shorts components:** Add `Playback speed` option to custom actions ([4c50517](https://github.com/anddea/revanced-patches/commit/4c50517693735078ff8aefe58b918e5240f2edb4))
* **YouTube & YouTube Music - Settings:** Allow to export API key for `Return YouTube Username` (Caution: Do not share with others) ([e86ae68](https://github.com/anddea/revanced-patches/commit/e86ae68198b0ff10f940b6a084839aabdad29271))
* **YouTube Music - Disable music video in album:** Remove `Dismiss queue` options ([5d8ce8e](https://github.com/anddea/revanced-patches/commit/5d8ce8eb08fc4fa62fd3f7175b345d5a105de993))
* **YouTube Music:** Add `Dark theme` patch, remove `Amoled` patch ([097845b](https://github.com/anddea/revanced-patches/commit/097845b3e6acabcaaf886adf6a34c6dce6798681))

# [3.2.0-dev.1](https://github.com/anddea/revanced-patches/compare/v3.1.0...v3.2.0-dev.1) (2025-01-05)


### Bug Fixes

* **YouTube - Custom branding icon:**  Restrict `Change splash icons` patch option to YouTube 19.16.39 and below ([65f8dae](https://github.com/anddea/revanced-patches/commit/65f8daeb2b69b916dbd358fd70315385f95550a6))
* **YouTube - Disable haptic feedback:** `Disable seek haptic feedback` doesn't work ([9039b45](https://github.com/anddea/revanced-patches/commit/9039b45f1f557128b9eb17a8030819e9c507255b))
* **YouTube - Overlay buttons:** Restrict `Bottom margin` and `Wider between-buttons space` patch options to YouTube 19.16.39 and below ([93250cc](https://github.com/anddea/revanced-patches/commit/93250cc3cecdfab84468a8a4860d3fb13e94b75f))
* **YouTube Music - Custom header:** Not working on YouTube Music 7.25.53 ([a7c7d36](https://github.com/anddea/revanced-patches/commit/a7c7d364628bf917cfe5a3f4ce8fe98f987b48be))


### Features

* **YouTube - Change start page:** Add more start page options ([34070ef](https://github.com/anddea/revanced-patches/commit/34070efae41ec13bb0a435ad22011238998d1261))
* **YouTube - Custom branding icon:** Add `Squid Game` icon ([e943124](https://github.com/anddea/revanced-patches/commit/e9431241c762bee6127cc26abcbbe24f82088304))
* **YouTube - Fullscreen components:** Remove `Force fullscreen` setting, add `Enter fullscreen mode` and `Exit fullscreen mode` settings ([155f223](https://github.com/anddea/revanced-patches/commit/155f2233222cc92a9d1315c9a3e036ecc613c12c))
* **YouTube - Spoof streaming data:** Remove `Use Android clients only` setting, restore `Force iOS AVC` setting ([23b886c](https://github.com/anddea/revanced-patches/commit/23b886c3345fe87527b02fbdca5d774ee5d476f0))
* **YouTube - Swipe controls:** Add `Disable swipe to enter fullscreen mode` & `Disable swipe to exit fullscreen mode` settings ([5b164e1](https://github.com/anddea/revanced-patches/commit/5b164e113d405f547f6767d5df84c192a1c55838))
* **YouTube Music:** Add `Disable music video in album` patch ([4cfe879](https://github.com/anddea/revanced-patches/commit/4cfe87913338620873a01010a6c03f9e0af2c86c))

# [3.1.0](https://github.com/anddea/revanced-patches/compare/v3.0.0...v3.1.0) (2024-12-28)


### Bug Fixes

* **YouTube - Custom branding icon:** Missing string for `Xisr Holiday` ([f18649f](https://github.com/anddea/revanced-patches/commit/f18649f8e594e1ecb5744ffc101749065fc3f29c))


### Features

* **YouTube - Custom branding icon:** Add `Xisr Holiday` icon ([7ca94a6](https://github.com/anddea/revanced-patches/commit/7ca94a664457980346aba83e41a41375a9557bf0))

# [3.1.0-dev.2](https://github.com/anddea/revanced-patches/compare/v3.1.0-dev.1...v3.1.0-dev.2) (2024-12-27)


### Bug Fixes

* **YouTube - Custom branding icon:** Missing string for `Xisr Holiday` ([f18649f](https://github.com/anddea/revanced-patches/commit/f18649f8e594e1ecb5744ffc101749065fc3f29c))

# [3.1.0-dev.1](https://github.com/anddea/revanced-patches/compare/v3.0.0...v3.1.0-dev.1) (2024-12-27)


### Features

* **YouTube - Custom branding icon:** Add `Xisr Holiday` icon ([7ca94a6](https://github.com/anddea/revanced-patches/commit/7ca94a664457980346aba83e41a41375a9557bf0))

# [3.0.0](https://github.com/anddea/revanced-patches/compare/v2.231.0...v3.0.0) (2024-12-25)


### Bug Fixes

* **Reddit - Hide ads:** `Hide ads` patch fails on `2024.17.0` ([8426f74](https://github.com/anddea/revanced-patches/commit/8426f7471e1a54963cb56131f3e1362068375d1b))
* **YouTube - Custom branding icon:** Patch option `restoreOldSplashAnimation` not working in YouTube 19.32.39+ ([b81d32e](https://github.com/anddea/revanced-patches/commit/b81d32eea4ca5ba26c6294d9467f6823d2088ca0))
* **YouTube - Enable gradient loading screen:** `Enable gradient loading screen` not working on YouTube 19.34.42+ ([d6b6a42](https://github.com/anddea/revanced-patches/commit/d6b6a427e31e3324163679735b7dceac0234460a))
* **YouTube - Hide ads:** Hide new type of featured promotions ([c1dadc0](https://github.com/anddea/revanced-patches/commit/c1dadc0e2b45149974d8a50c2d7de0e05e1537a2))
* **YouTube - Hide feed components:** `Hide carousel shelf` hiding in library in certain situations ([10e4667](https://github.com/anddea/revanced-patches/commit/10e466737ac09f4ab328d520c211a9b1a8e413ab))
* **YouTube - Hide feed components:** `Hide carousel shelf` hiding in library in certain situations ([6323421](https://github.com/anddea/revanced-patches/commit/6323421d7c3a99c278258f19ca36a489b6345875))
* **YouTube - Hide feed components:** `Hide carousel shelf` not hiding in home feed in certain situations ([0c690b1](https://github.com/anddea/revanced-patches/commit/0c690b1ee732764588ef600f37097b662b11e902))
* **YouTube - Hide feed components:** New kind of community posts are not hidden ([a58ed6b](https://github.com/anddea/revanced-patches/commit/a58ed6b19727940f28b8e1d1247dcd742942495c))
* **YouTube - Hide player flyout menu:** `Sleep timer menu` always hidden in YouTube 19.34.42 ([fa42f5f](https://github.com/anddea/revanced-patches/commit/fa42f5f820772fddba720f9895a21b7f21c2182f))
* **YouTube - MaterialYou:** Theme not applied to notification dots in YouTube 19.34.42+ ([fd31d87](https://github.com/anddea/revanced-patches/commit/fd31d87ba5925305882d761f3455c05007988ddf))
* **YouTube - Miniplayer:** Use estimated maximum on screen size for devices with low density screens ([efeb5fb](https://github.com/anddea/revanced-patches/commit/efeb5fba02d660bfd3f19b59fc1ef21ba11ea062))
* **YouTube - Overlay buttons:** Play all button did not work for all videos when using all content by time ascending ([e4e51f5](https://github.com/anddea/revanced-patches/commit/e4e51f583ebbf2986a1077860503e3e94c3a3f05))
* **YouTube - Player components:** `Hide seek message` not working on YouTube 19.34.42 ([8cb3b4b](https://github.com/anddea/revanced-patches/commit/8cb3b4b91ae9531824a124ae897b1d9729f8f340))
* **YouTube - Return YouTube Dislike:** Show Shorts dislikes with new A/B button icons ([ad0d15e](https://github.com/anddea/revanced-patches/commit/ad0d15e832c0a51997c35780d880f1bcb2a8b495))
* **YouTube - Seekbar components:** `Custom seekbar color` not applied to gradient seekbar in YouTube 19.34.42 ([b3ac64c](https://github.com/anddea/revanced-patches/commit/b3ac64c05a44d8b7d035de94f2d9cec26d7514f3))
* **YouTube - Seekbr components:** Reverse start and end colors for Cairo seekbar ([e9bd106](https://github.com/anddea/revanced-patches/commit/e9bd106114c1669426d10830b544d7936a0728a1))
* **YouTube - Shorts components:** `Hide Shorts shelves` not hiding in home feed in certain situations ([3481e01](https://github.com/anddea/revanced-patches/commit/3481e01a7c224d262ec7b23e1f132787dc3f838e))
* **YouTube - Shorts components:** Do not hide Shorts action buttons on app first launch ([f5cd017](https://github.com/anddea/revanced-patches/commit/f5cd0173a845352da7d4d5d13f5d545eaf8217b1))
* **YouTube - Shorts components:** Patch failing during building with certain patch selection ([a442ff3](https://github.com/anddea/revanced-patches/commit/a442ff38ca1a4ee9372fb4bf1bbdc8f8c67a1c20))
* **YouTube - SponsorBlock:** Fix create new segment crash on tablet custom roms ([58b5fbf](https://github.com/anddea/revanced-patches/commit/58b5fbfcc77d46831f61a3099fbf37c01ae2b2ba))
* **YouTube - Spoof streaming data:** Fix memory leak in `ByteArrayOutputStream` ([42d7bbe](https://github.com/anddea/revanced-patches/commit/42d7bbe8da244c73802e37cab646ccad590d7bdb))
* **YouTube - Spoof streaming data:** On `iOS` clients, livestreams always start from the beginning ([4e60bf5](https://github.com/anddea/revanced-patches/commit/4e60bf514bd5480e35bb102d2f4758f766b311a8))
* **YouTube - Spoof streaming data:** Videos end 1 second early on iOS client ([b2cc033](https://github.com/anddea/revanced-patches/commit/b2cc03320e934532425d852ac5832dffdfefb98c))
* **YouTube - Theme:** Splash background color not applied in latest YouTube client ([a8c4462](https://github.com/anddea/revanced-patches/commit/a8c446222b9a75e0c74af78dfe029334d8f3dfa0))
* **YouTube - Toolbar components:** `Hide voice search button` setting does not work ([cb6868a](https://github.com/anddea/revanced-patches/commit/cb6868a8eb46b75f4741ea58adb684aa9c37b4d3))
* **YouTube - Video playback:** Applying default video quality to Shorts causes the beginning of the shorts to get stuck in a loop ([9c4c56e](https://github.com/anddea/revanced-patches/commit/9c4c56eefa65b1c3f61e23cf78375272b33e679f))
* **YouTube - Video playback:** Correctly set default quality when changing from a low quality video ([8cbe976](https://github.com/anddea/revanced-patches/commit/8cbe9766a4f26aeee909a799b834c4c85efd7e9d))
* **YouTube - VideoInformation:** Channel name not fetched in YouTube 19.34.42 ([2e19453](https://github.com/anddea/revanced-patches/commit/2e194533eb9c7169fdbd6ec321422dca19d54a34))
* **YouTube - Visual preferences icons:** Add missing icons in the Manager ([a9b443a](https://github.com/anddea/revanced-patches/commit/a9b443a738ca6f94a98ee32d9cd7ad0837ce66a8))
* **YouTube & YouTube Music - Custom branding icon:** Patching fails in some environments when the path entered in the patch options contains uppercase letters ([786bc36](https://github.com/anddea/revanced-patches/commit/786bc36e2a99ae9b2c15c7659c3ac1f4c9ee26f6))
* **YouTube Music - Hide action bar components:** `Hide Download button` setting not working in YouTube Music 7.25.52 ([85dfb09](https://github.com/anddea/revanced-patches/commit/85dfb09521cff167e9029b25d48c9d84a33ed57b))
* **YouTube Music - SponsorBlock:** `Change segment behavior` and `About` sections are hidden in the settings ([176adb8](https://github.com/anddea/revanced-patches/commit/176adb89102f96c22e8a437d019c688df933e2dd))
* **YouTube Music - Spoof client:** Action bar not loading as of YouTube Music 7.17.51 ([943c288](https://github.com/anddea/revanced-patches/commit/943c28866ab7af53fb986b648c87f8baf0d67ff9))
* **YouTube Music - Visual preferences icons:** Custom branding icons did not work ([45fa7fd](https://github.com/anddea/revanced-patches/commit/45fa7fd9169218bd0cee46b8413aee7611212b0b))
* **YouTube Music:** App crashes when including `Hide action bar components` patch ([e7646e2](https://github.com/anddea/revanced-patches/commit/e7646e2410e6e622207ddf8b89011d3507f1ea30))
* **YouTube:** Splash screen background color does not change in dark mode if `Theme` patch is excluded ([28df1b4](https://github.com/anddea/revanced-patches/commit/28df1b4172262719fcc86b038e4a617bce0dc6e9))
* **YouTube:** When clicking on timestamps in comments, playback speed sometimes changes to 1.0x (unpatched YouTube bug) ([93c4bf8](https://github.com/anddea/revanced-patches/commit/93c4bf8fb63fe7f06f3908bc6e755c568f86667f))


### Code Refactoring

* Bump ReVanced Patcher & merge integrations ([7dde697](https://github.com/anddea/revanced-patches/commit/7dde697995b3fa02749eff52cf50d1f903fc54ef))


### Features

* **YouTube - Custom branding icon:** Add `YouTube Black` icon ([e706c5f](https://github.com/anddea/revanced-patches/commit/e706c5fc67c2318505ea1e5588437bba0040c85a))
* **YouTube - Custom branding icon:** Restrict the version that can use the patch option `Restore old splash animation` to 19.16.39 (deprecated) ([8589c5a](https://github.com/anddea/revanced-patches/commit/8589c5afc4b84ef680f56dee7b93ad3e93df9985))
* **YouTube - Navigation bar components:** Add `Disable translucent status bar` setting ([fe09dbc](https://github.com/anddea/revanced-patches/commit/fe09dbcece9324f224950cd784caabf2db64bf6c))
* **YouTube - Navigation bar components:** Add `Enable translucent status bar` setting (for YouTube 19.25+) ([2cf269b](https://github.com/anddea/revanced-patches/commit/2cf269bcda307b6546d7ab82d5fcd33bc8c0b329))
* **YouTube - Navigation bar components:** Add missing resource for Cairo notification icon (YouTube 19.34.42+) ([2982725](https://github.com/anddea/revanced-patches/commit/2982725d8a9fdd81280d9ba79425d0bd05b3431d))
* **YouTube - Navigation bar components:** Bring back`Enable translucent navigation bar` setting ([158f8da](https://github.com/anddea/revanced-patches/commit/158f8da6c7432c9df07a3b91d7c25f87ec14aaef))
* **YouTube - Navigation bar components:** Separate `Enable translucent navigation bar` setting into `Disable light translucent bar` and `Disable dark translucent bar` settings ([602de6e](https://github.com/anddea/revanced-patches/commit/602de6e9692c1af4ab892726305ce2e6d4a04f08))
* **YouTube - Overlay buttons:** Replace `Time-ordered playlist` button with `Play all` button ([5a15809](https://github.com/anddea/revanced-patches/commit/5a15809c96c4d6e988b196be8d0a85a828fe1d1b))
* **YouTube - Player components:** Add `Hide Chat summary in live chat` setting ([963dbe8](https://github.com/anddea/revanced-patches/commit/963dbe89970b64ff99d277bfada6c3dfb403f4bb))
* **YouTube - Remove background playback restrictions:** Add PiP mode support in Shorts ([4fc44b2](https://github.com/anddea/revanced-patches/commit/4fc44b2ba56c78aaa87b28396a0ef72e0e9fe3f9))
* **YouTube - Seekbar components:** Bring back `Enable Cairo seekbar` setting (for YouTube 19.23.40-19.32.36) ([fed8915](https://github.com/anddea/revanced-patches/commit/fed89158dd9dd63552362c580d4eebfd57715d68))
* **YouTube - Seekbar components:** Change default seekbar color to match new branding ([26d8ba6](https://github.com/anddea/revanced-patches/commit/26d8ba6c2bc2a81725bbf61a7bf3a4090175e156))
* **YouTube - Seekbar components:** Remove `Enable Cairo seekbar` setting, which is no longer needed (Enabled by default in YouTube 19.34.42) ([c12f4ae](https://github.com/anddea/revanced-patches/commit/c12f4aeddff61a1c2ac00c26c59777bd76e91f69))
* **YouTube - Shorts components:** Add `Change Shorts background repeat state` setting (YouTube 19.34.42+) ([84d6ccc](https://github.com/anddea/revanced-patches/commit/84d6ccc7cf738650bbfbf15b42fc5b1be02f3d98))
* **YouTube - Shorts components:** Add `Custom actions in toolbar` setting (YouTube 18.38.44+) ([6732b2b](https://github.com/anddea/revanced-patches/commit/6732b2b373b6e4208c2966f4ea262ebe49886f92))
* **YouTube - Shorts components:** Add `Custom actions` setting (YouTube 19.05.36+) ([ff5b527](https://github.com/anddea/revanced-patches/commit/ff5b5279d4c21eabeedaf2d6a1e8ae25871ae042))
* **YouTube - Shorts components:** Add `Restore old player layout` setting (YouTube 18.29.38 ~ 19.16.39) ([bf8afdd](https://github.com/anddea/revanced-patches/commit/bf8afddae275b9ef7568fb68398749d2b3f47941))
* **YouTube - Shorts components:** Add styles to custom actions dialog ([e95b064](https://github.com/anddea/revanced-patches/commit/e95b0643131bfe20ded2747734c34c603838812c))
* **YouTube - Spoof app version:** Add target version `19.26.42 - Disable Cairo icon in navigation and toolbar` and `19.33.37 - Restore old playback speed flyout panel` ([671e809](https://github.com/anddea/revanced-patches/commit/671e8098c516b05af82eb1609e6740e49d79838c))
* **YouTube - Spoof app version:** Remove obsolete `19.13.37` spoof target ([743999e](https://github.com/anddea/revanced-patches/commit/743999e864892f33ee4153950339edc8ffae2578))
* **YouTube - Spoof streaming data:** Add `iOS Compatibility mode` setting ([48b26eb](https://github.com/anddea/revanced-patches/commit/48b26eb9d2b5076248af96c2342fdcd7f29b8a51))
* **YouTube - Spoof streaming data:** Remove `Skip iOS livestream playback` setting (no longer needed) ([b5e507c](https://github.com/anddea/revanced-patches/commit/b5e507c7a3718843469f7e366f96a53d279c28a0))
* **YouTube - Spoof streaming data:** Rename the `iOS Compatibility mode` setting to `Skip iOS livestream playback` ([efbc77d](https://github.com/anddea/revanced-patches/commit/efbc77d6a0090cc15bec935aa993155cbf8bdd0c))
* **YouTube - Swipe controls:** Change the setting name `Enable watch panel gestures` to `Disable watch panel gestures`, and change the setting name `Enable swipe to change video` to `Disable swipe to change video` ([375cf3a](https://github.com/anddea/revanced-patches/commit/375cf3ad331c3823ee17cbea450f8e87510e58b0))
* **YouTube - Theme:** Add `Pale Blue`, `Pale Green`, `Pale Orange` light colors ([1bed931](https://github.com/anddea/revanced-patches/commit/1bed9310b7343f1d860c4738b512fce91ffc3895))
* **YouTube & YouTube Music - Settings:** Add `RVX settings summaries` to patch options ([6211b44](https://github.com/anddea/revanced-patches/commit/6211b448c9979218fe566c8c00e69c09ebe37790))
* **YouTube Music - Custom branding icon:** Delete old `Revancify Yellow` icon ([#893](https://github.com/anddea/revanced-patches/issues/893)) ([0c09f4d](https://github.com/anddea/revanced-patches/commit/0c09f4df563c57f9645506f04fb8ca8f1a399334))
* **YouTube Music - Hide action bar components:** Limit the available versions of the `Override Download action button` setting to 7.16.53 ([16ead35](https://github.com/anddea/revanced-patches/commit/16ead35768678e7ac4a3327635a2f6f3ecf6bce2))
* **YouTube Music - Hide ads:** Changed the default value of `Hide fullscreen ads` setting to off and added a warning to the setting ([d337d21](https://github.com/anddea/revanced-patches/commit/d337d2115ef78fd1b2c8d2fd2e528d913b7978e9))
* **YouTube Music - Hide player flyout menu:** Add `Hide Speed dial menu` setting ([42b6bd5](https://github.com/anddea/revanced-patches/commit/42b6bd5e994c3fc22457bf79bfbc55cd15de5734))
* **YouTube Music - Spoof client:** Add `Use old client` and `Default client` settings ([bb3bd2a](https://github.com/anddea/revanced-patches/commit/bb3bd2a9d799c0177ad39c8d59b0884c510b5864))
* **YouTube Music - Spoof client:** Limit support version to 7.16.53 and change default client preset ([20beb64](https://github.com/anddea/revanced-patches/commit/20beb648ae675e313ff099da4dbdf6d6b91e9285))
* **YouTube Music:** Add `Disable DRC audio` patch ([a3b458d](https://github.com/anddea/revanced-patches/commit/a3b458d50f769cd35d7e7b5ff9144aec0f8dc199))
* **YouTube Music:** Add `Spoof client` patch ([09c7967](https://github.com/anddea/revanced-patches/commit/09c796784cbd70fde471773d2ecb5f2123855b73))
* **YouTube Music:** Add `Spoof streaming data` patch ([ef14e5a](https://github.com/anddea/revanced-patches/commit/ef14e5acc93e9a9ad5d9eef861023f1d5623e4ff))
* **YouTube Music:** Support version `7.25.52` ([d8fac8b](https://github.com/anddea/revanced-patches/commit/d8fac8b82c5983efd8096f533e175befe4ba396a))
* **YouTube:** Support version `19.34.42` ([2018306](https://github.com/anddea/revanced-patches/commit/2018306d5f578ac9915f0a6001391999896fdacc))
* **YouTube:** Support version `19.38.41` ([756e02f](https://github.com/anddea/revanced-patches/commit/756e02f91a642936f5ab502dcfc33d05eff6eabd))
* **YouTube:** Support version `19.44.39` ([22419fd](https://github.com/anddea/revanced-patches/commit/22419fd9d53bd2234283423a8e9fec30b1fff3fc))


### BREAKING CHANGES

* Patches and Integrations are now merged

# [3.0.0-dev.8](https://github.com/anddea/revanced-patches/compare/v3.0.0-dev.7...v3.0.0-dev.8) (2024-12-23)


### Features

* **YouTube - Navigation bar components:** Add `Enable translucent status bar` setting (for YouTube 19.25+) ([2cf269b](https://github.com/anddea/revanced-patches/commit/2cf269bcda307b6546d7ab82d5fcd33bc8c0b329))

# [3.0.0-dev.7](https://github.com/anddea/revanced-patches/compare/v3.0.0-dev.6...v3.0.0-dev.7) (2024-12-23)


### Bug Fixes

* **Reddit - Hide ads:** `Hide ads` patch fails on `2024.17.0` ([8426f74](https://github.com/anddea/revanced-patches/commit/8426f7471e1a54963cb56131f3e1362068375d1b))
* **YouTube - Shorts components:** Patch failing during building with certain patch selection ([a442ff3](https://github.com/anddea/revanced-patches/commit/a442ff38ca1a4ee9372fb4bf1bbdc8f8c67a1c20))
* **YouTube - Toolbar components:** `Hide voice search button` setting does not work ([cb6868a](https://github.com/anddea/revanced-patches/commit/cb6868a8eb46b75f4741ea58adb684aa9c37b4d3))
* **YouTube Music:** App crashes when including `Hide action bar components` patch ([e7646e2](https://github.com/anddea/revanced-patches/commit/e7646e2410e6e622207ddf8b89011d3507f1ea30))


### Features

* **YouTube - Navigation bar components:** Bring back`Enable translucent navigation bar` setting ([158f8da](https://github.com/anddea/revanced-patches/commit/158f8da6c7432c9df07a3b91d7c25f87ec14aaef))
* **YouTube - Seekbar components:** Bring back `Enable Cairo seekbar` setting (for YouTube 19.23.40-19.32.36) ([fed8915](https://github.com/anddea/revanced-patches/commit/fed89158dd9dd63552362c580d4eebfd57715d68))
* **YouTube Music - Spoof client:** Limit support version to 7.16.53 and change default client preset ([20beb64](https://github.com/anddea/revanced-patches/commit/20beb648ae675e313ff099da4dbdf6d6b91e9285))

# [3.0.0-dev.6](https://github.com/anddea/revanced-patches/compare/v3.0.0-dev.5...v3.0.0-dev.6) (2024-12-21)


### Bug Fixes

* **YouTube - Custom branding icon:** Patch option `restoreOldSplashAnimation` not working in YouTube 19.32.39+ ([b81d32e](https://github.com/anddea/revanced-patches/commit/b81d32eea4ca5ba26c6294d9467f6823d2088ca0))
* **YouTube - Hide feed components:** `Hide carousel shelf` hiding in library in certain situations ([10e4667](https://github.com/anddea/revanced-patches/commit/10e466737ac09f4ab328d520c211a9b1a8e413ab))
* **YouTube - Miniplayer:** Use estimated maximum on screen size for devices with low density screens ([efeb5fb](https://github.com/anddea/revanced-patches/commit/efeb5fba02d660bfd3f19b59fc1ef21ba11ea062))
* **YouTube - Theme:** Splash background color not applied in latest YouTube client ([a8c4462](https://github.com/anddea/revanced-patches/commit/a8c446222b9a75e0c74af78dfe029334d8f3dfa0))
* **YouTube - Video playback:** Applying default video quality to Shorts causes the beginning of the shorts to get stuck in a loop ([9c4c56e](https://github.com/anddea/revanced-patches/commit/9c4c56eefa65b1c3f61e23cf78375272b33e679f))
* **YouTube Music - Hide action bar components:** `Hide Download button` setting not working in YouTube Music 7.25.52 ([85dfb09](https://github.com/anddea/revanced-patches/commit/85dfb09521cff167e9029b25d48c9d84a33ed57b))
* **YouTube Music - SponsorBlock:** `Change segment behavior` and `About` sections are hidden in the settings ([176adb8](https://github.com/anddea/revanced-patches/commit/176adb89102f96c22e8a437d019c688df933e2dd))
* **YouTube:** Splash screen background color does not change in dark mode if `Theme` patch is excluded ([28df1b4](https://github.com/anddea/revanced-patches/commit/28df1b4172262719fcc86b038e4a617bce0dc6e9))
* **YouTube:** When clicking on timestamps in comments, playback speed sometimes changes to 1.0x (unpatched YouTube bug) ([93c4bf8](https://github.com/anddea/revanced-patches/commit/93c4bf8fb63fe7f06f3908bc6e755c568f86667f))


### Features

* **YouTube - Navigation bar components:** Add `Disable translucent status bar` setting ([fe09dbc](https://github.com/anddea/revanced-patches/commit/fe09dbcece9324f224950cd784caabf2db64bf6c))
* **YouTube - Navigation bar components:** Separate `Enable translucent navigation bar` setting into `Disable light translucent bar` and `Disable dark translucent bar` settings ([602de6e](https://github.com/anddea/revanced-patches/commit/602de6e9692c1af4ab892726305ce2e6d4a04f08))
* **YouTube - Shorts components:** Add `Restore old player layout` setting (YouTube 18.29.38 ~ 19.16.39) ([bf8afdd](https://github.com/anddea/revanced-patches/commit/bf8afddae275b9ef7568fb68398749d2b3f47941))
* **YouTube - Shorts components:** Add styles to custom actions dialog ([e95b064](https://github.com/anddea/revanced-patches/commit/e95b0643131bfe20ded2747734c34c603838812c))
* **YouTube - Swipe controls:** Change the setting name `Enable watch panel gestures` to `Disable watch panel gestures`, and change the setting name `Enable swipe to change video` to `Disable swipe to change video` ([375cf3a](https://github.com/anddea/revanced-patches/commit/375cf3ad331c3823ee17cbea450f8e87510e58b0))
* **YouTube Music - Hide action bar components:** Limit the available versions of the `Override Download action button` setting to 7.16.53 ([16ead35](https://github.com/anddea/revanced-patches/commit/16ead35768678e7ac4a3327635a2f6f3ecf6bce2))
* **YouTube Music - Spoof client:** Add `Use old client` and `Default client` settings ([bb3bd2a](https://github.com/anddea/revanced-patches/commit/bb3bd2a9d799c0177ad39c8d59b0884c510b5864))
* **YouTube:** Support version `19.44.39` ([22419fd](https://github.com/anddea/revanced-patches/commit/22419fd9d53bd2234283423a8e9fec30b1fff3fc))

# [3.0.0-dev.5](https://github.com/anddea/revanced-patches/compare/v3.0.0-dev.4...v3.0.0-dev.5) (2024-12-17)


### Bug Fixes

* **YouTube - Enable gradient loading screen:** `Enable gradient loading screen` not working on YouTube 19.34.42+ ([d6b6a42](https://github.com/anddea/revanced-patches/commit/d6b6a427e31e3324163679735b7dceac0234460a))
* **YouTube - Hide ads:** Hide new type of featured promotions ([c1dadc0](https://github.com/anddea/revanced-patches/commit/c1dadc0e2b45149974d8a50c2d7de0e05e1537a2))
* **YouTube - Hide feed components:** `Hide carousel shelf` hiding in library in certain situations ([6323421](https://github.com/anddea/revanced-patches/commit/6323421d7c3a99c278258f19ca36a489b6345875))
* **YouTube - Hide feed components:** `Hide carousel shelf` not hiding in home feed in certain situations ([0c690b1](https://github.com/anddea/revanced-patches/commit/0c690b1ee732764588ef600f37097b662b11e902))
* **YouTube - Hide feed components:** New kind of community posts are not hidden ([a58ed6b](https://github.com/anddea/revanced-patches/commit/a58ed6b19727940f28b8e1d1247dcd742942495c))
* **YouTube - Hide player flyout menu:** `Sleep timer menu` always hidden in YouTube 19.34.42 ([fa42f5f](https://github.com/anddea/revanced-patches/commit/fa42f5f820772fddba720f9895a21b7f21c2182f))
* **YouTube - MaterialYou:** Theme not applied to notification dots in YouTube 19.34.42+ ([fd31d87](https://github.com/anddea/revanced-patches/commit/fd31d87ba5925305882d761f3455c05007988ddf))
* **YouTube - Player components:** `Hide seek message` not working on YouTube 19.34.42 ([8cb3b4b](https://github.com/anddea/revanced-patches/commit/8cb3b4b91ae9531824a124ae897b1d9729f8f340))
* **YouTube - Seekbar components:** `Custom seekbar color` not applied to gradient seekbar in YouTube 19.34.42 ([b3ac64c](https://github.com/anddea/revanced-patches/commit/b3ac64c05a44d8b7d035de94f2d9cec26d7514f3))
* **YouTube - Shorts components:** `Hide Shorts shelves` not hiding in home feed in certain situations ([3481e01](https://github.com/anddea/revanced-patches/commit/3481e01a7c224d262ec7b23e1f132787dc3f838e))
* **YouTube - Spoof streaming data:** On `iOS` clients, livestreams always start from the beginning ([4e60bf5](https://github.com/anddea/revanced-patches/commit/4e60bf514bd5480e35bb102d2f4758f766b311a8))
* **YouTube - Spoof streaming data:** Videos end 1 second early on iOS client ([b2cc033](https://github.com/anddea/revanced-patches/commit/b2cc03320e934532425d852ac5832dffdfefb98c))
* **YouTube - VideoInformation:** Channel name not fetched in YouTube 19.34.42 ([2e19453](https://github.com/anddea/revanced-patches/commit/2e194533eb9c7169fdbd6ec321422dca19d54a34))
* **YouTube & YouTube Music - Custom branding icon:** Patching fails in some environments when the path entered in the patch options contains uppercase letters ([786bc36](https://github.com/anddea/revanced-patches/commit/786bc36e2a99ae9b2c15c7659c3ac1f4c9ee26f6))
* **YouTube Music - Spoof client:** Action bar not loading as of YouTube Music 7.17.51 ([943c288](https://github.com/anddea/revanced-patches/commit/943c28866ab7af53fb986b648c87f8baf0d67ff9))


### Features

* **YouTube - Custom branding icon:** Add `YouTube Black` icon ([e706c5f](https://github.com/anddea/revanced-patches/commit/e706c5fc67c2318505ea1e5588437bba0040c85a))
* **YouTube - Custom branding icon:** Restrict the version that can use the patch option `Restore old splash animation` to 19.16.39 (deprecated) ([8589c5a](https://github.com/anddea/revanced-patches/commit/8589c5afc4b84ef680f56dee7b93ad3e93df9985))
* **YouTube - Navigation bar components:** Add missing resource for Cairo notification icon (YouTube 19.34.42+) ([2982725](https://github.com/anddea/revanced-patches/commit/2982725d8a9fdd81280d9ba79425d0bd05b3431d))
* **YouTube - Player components:** Add `Hide Chat summary in live chat` setting ([963dbe8](https://github.com/anddea/revanced-patches/commit/963dbe89970b64ff99d277bfada6c3dfb403f4bb))
* **YouTube - Remove background playback restrictions:** Add PiP mode support in Shorts ([4fc44b2](https://github.com/anddea/revanced-patches/commit/4fc44b2ba56c78aaa87b28396a0ef72e0e9fe3f9))
* **YouTube - Seekbar components:** Change default seekbar color to match new branding ([26d8ba6](https://github.com/anddea/revanced-patches/commit/26d8ba6c2bc2a81725bbf61a7bf3a4090175e156))
* **YouTube - Seekbar components:** Remove `Enable Cairo seekbar` setting, which is no longer needed (Enabled by default in YouTube 19.34.42) ([c12f4ae](https://github.com/anddea/revanced-patches/commit/c12f4aeddff61a1c2ac00c26c59777bd76e91f69))
* **YouTube - Shorts components:** Add `Change Shorts background repeat state` setting (YouTube 19.34.42+) ([84d6ccc](https://github.com/anddea/revanced-patches/commit/84d6ccc7cf738650bbfbf15b42fc5b1be02f3d98))
* **YouTube - Shorts components:** Add `Custom actions in toolbar` setting (YouTube 18.38.44+) ([6732b2b](https://github.com/anddea/revanced-patches/commit/6732b2b373b6e4208c2966f4ea262ebe49886f92))
* **YouTube - Shorts components:** Add `Custom actions` setting (YouTube 19.05.36+) ([ff5b527](https://github.com/anddea/revanced-patches/commit/ff5b5279d4c21eabeedaf2d6a1e8ae25871ae042))
* **YouTube - Spoof app version:** Add target version `19.26.42 - Disable Cairo icon in navigation and toolbar` and `19.33.37 - Restore old playback speed flyout panel` ([671e809](https://github.com/anddea/revanced-patches/commit/671e8098c516b05af82eb1609e6740e49d79838c))
* **YouTube - Spoof streaming data:** Remove `Skip iOS livestream playback` setting (no longer needed) ([b5e507c](https://github.com/anddea/revanced-patches/commit/b5e507c7a3718843469f7e366f96a53d279c28a0))
* **YouTube & YouTube Music - Settings:** Add `RVX settings summaries` to patch options ([6211b44](https://github.com/anddea/revanced-patches/commit/6211b448c9979218fe566c8c00e69c09ebe37790))
* **YouTube Music - Custom branding icon:** Delete old `Revancify Yellow` icon ([#893](https://github.com/anddea/revanced-patches/issues/893)) ([0c09f4d](https://github.com/anddea/revanced-patches/commit/0c09f4df563c57f9645506f04fb8ca8f1a399334))
* **YouTube Music - Hide player flyout menu:** Add `Hide Speed dial menu` setting ([42b6bd5](https://github.com/anddea/revanced-patches/commit/42b6bd5e994c3fc22457bf79bfbc55cd15de5734))
* **YouTube Music:** Add `Disable DRC audio` patch ([a3b458d](https://github.com/anddea/revanced-patches/commit/a3b458d50f769cd35d7e7b5ff9144aec0f8dc199))
* **YouTube Music:** Add `Spoof streaming data` patch ([ef14e5a](https://github.com/anddea/revanced-patches/commit/ef14e5acc93e9a9ad5d9eef861023f1d5623e4ff))
* **YouTube Music:** Support version `7.25.52` ([d8fac8b](https://github.com/anddea/revanced-patches/commit/d8fac8b82c5983efd8096f533e175befe4ba396a))
* **YouTube:** Support version `19.38.41` ([756e02f](https://github.com/anddea/revanced-patches/commit/756e02f91a642936f5ab502dcfc33d05eff6eabd))

# [3.0.0-dev.4](https://github.com/anddea/revanced-patches/compare/v3.0.0-dev.3...v3.0.0-dev.4) (2024-12-12)


### Bug Fixes

* **YouTube Music - Visual preferences icons:** Custom branding icons did not work ([45fa7fd](https://github.com/anddea/revanced-patches/commit/45fa7fd9169218bd0cee46b8413aee7611212b0b))

# [3.0.0-dev.3](https://github.com/anddea/revanced-patches/compare/v3.0.0-dev.2...v3.0.0-dev.3) (2024-12-12)


### Bug Fixes

* **YouTube - Overlay buttons:** Play all button did not work for all videos when using all content by time ascending ([e4e51f5](https://github.com/anddea/revanced-patches/commit/e4e51f583ebbf2986a1077860503e3e94c3a3f05))
* **YouTube - Seekbr components:** Reverse start and end colors for Cairo seekbar ([e9bd106](https://github.com/anddea/revanced-patches/commit/e9bd106114c1669426d10830b544d7936a0728a1))

# [3.0.0-dev.2](https://github.com/anddea/revanced-patches/compare/v3.0.0-dev.1...v3.0.0-dev.2) (2024-12-12)


### Bug Fixes

* **YouTube - Visual preferences icons:** Add missing icons in the Manager ([a9b443a](https://github.com/anddea/revanced-patches/commit/a9b443a738ca6f94a98ee32d9cd7ad0837ce66a8))

# [3.0.0-dev.1](https://github.com/anddea/revanced-patches/compare/v2.232.0-dev.1...v3.0.0-dev.1) (2024-12-11)


### Bug Fixes

* **YouTube - Return YouTube Dislike:** Show Shorts dislikes with new A/B button icons ([ad0d15e](https://github.com/anddea/revanced-patches/commit/ad0d15e832c0a51997c35780d880f1bcb2a8b495))
* **YouTube - Shorts components:** Do not hide Shorts action buttons on app first launch ([f5cd017](https://github.com/anddea/revanced-patches/commit/f5cd0173a845352da7d4d5d13f5d545eaf8217b1))
* **YouTube - SponsorBlock:** Fix create new segment crash on tablet custom roms ([58b5fbf](https://github.com/anddea/revanced-patches/commit/58b5fbfcc77d46831f61a3099fbf37c01ae2b2ba))
* **YouTube - Spoof streaming data:** Fix memory leak in `ByteArrayOutputStream` ([42d7bbe](https://github.com/anddea/revanced-patches/commit/42d7bbe8da244c73802e37cab646ccad590d7bdb))
* **YouTube - Video playback:** Correctly set default quality when changing from a low quality video ([8cbe976](https://github.com/anddea/revanced-patches/commit/8cbe9766a4f26aeee909a799b834c4c85efd7e9d))


### Code Refactoring

* Bump ReVanced Patcher & merge integrations ([7dde697](https://github.com/anddea/revanced-patches/commit/7dde697995b3fa02749eff52cf50d1f903fc54ef))


### Features

* **YouTube - Overlay buttons:** Replace `Time-ordered playlist` button with `Play all` button ([5a15809](https://github.com/anddea/revanced-patches/commit/5a15809c96c4d6e988b196be8d0a85a828fe1d1b))
* **YouTube - Spoof streaming data:** Rename the `iOS Compatibility mode` setting to `Skip iOS livestream playback` ([efbc77d](https://github.com/anddea/revanced-patches/commit/efbc77d6a0090cc15bec935aa993155cbf8bdd0c))
* **YouTube - Theme:** Add `Pale Blue`, `Pale Green`, `Pale Orange` light colors ([1bed931](https://github.com/anddea/revanced-patches/commit/1bed9310b7343f1d860c4738b512fce91ffc3895))
* **YouTube Music - Hide ads:** Changed the default value of `Hide fullscreen ads` setting to off and added a warning to the setting ([d337d21](https://github.com/anddea/revanced-patches/commit/d337d2115ef78fd1b2c8d2fd2e528d913b7978e9))
* **YouTube Music:** Add `Spoof client` patch ([09c7967](https://github.com/anddea/revanced-patches/commit/09c796784cbd70fde471773d2ecb5f2123855b73))
* **YouTube:** Support version `19.34.42` ([2018306](https://github.com/anddea/revanced-patches/commit/2018306d5f578ac9915f0a6001391999896fdacc))


### BREAKING CHANGES

* Patches and Integrations are now merged

# [2.232.0-dev.1](https://github.com/anddea/revanced-patches/compare/v2.231.0...v2.232.0-dev.1) (2024-11-10)


### Features

* **YouTube - Spoof app version:** Remove obsolete `19.13.37` spoof target ([743999e](https://github.com/anddea/revanced-patches/commit/743999e864892f33ee4153950339edc8ffae2578))
* **YouTube - Spoof streaming data:** Add `iOS Compatibility mode` setting ([48b26eb](https://github.com/anddea/revanced-patches/commit/48b26eb9d2b5076248af96c2342fdcd7f29b8a51))

# [2.231.0](https://github.com/anddea/revanced-patches/compare/v2.230.0...v2.231.0) (2024-11-07)


### Bug Fixes

* **YouTube - Overlay buttons:** Support A/B player layout ([a58c3df](https://github.com/anddea/revanced-patches/commit/a58c3dfbc6573adc56d7ea600bf66f5cb885ac73))
* **YouTube - Spoof app version:** Remove obsolete `17.33.42` spoof target ([1220449](https://github.com/anddea/revanced-patches/commit/1220449f2ac46f2dd5319441f82cc7de56e1efb6))


### Features

* **YouTube - Description components:** Add `Hide AI-generated video summary section` setting ([fef16e8](https://github.com/anddea/revanced-patches/commit/fef16e84d05be391b301e09d7958d685d4d9df38))
* **YouTube - Hide ads:** Add `Hide player shopping shelf` setting ([320aa48](https://github.com/anddea/revanced-patches/commit/320aa485f917ef612e12b5bca27a307c2961a57c))
* **YouTube - Hide feed components:** Add `Hide floating button` setting ([da4dd43](https://github.com/anddea/revanced-patches/commit/da4dd43bb1b3a493fb1f4480fca2f9471e431437))
* **YouTube - Seekbar components:** Add `Enable high quality thumbnails` setting ([a0476b5](https://github.com/anddea/revanced-patches/commit/a0476b59b5c724cc1da232df0757ee9797edf505))

# [2.231.0-dev.2](https://github.com/anddea/revanced-patches/compare/v2.231.0-dev.1...v2.231.0-dev.2) (2024-11-06)


### Bug Fixes

* **YouTube - Overlay buttons:** Support A/B player layout ([a58c3df](https://github.com/anddea/revanced-patches/commit/a58c3dfbc6573adc56d7ea600bf66f5cb885ac73))
* **YouTube - Spoof app version:** Remove obsolete `17.33.42` spoof target ([1220449](https://github.com/anddea/revanced-patches/commit/1220449f2ac46f2dd5319441f82cc7de56e1efb6))


### Features

* **YouTube - Description components:** Add `Hide AI-generated video summary section` setting ([fef16e8](https://github.com/anddea/revanced-patches/commit/fef16e84d05be391b301e09d7958d685d4d9df38))

# [2.231.0-dev.1](https://github.com/anddea/revanced-patches/compare/v2.230.0...v2.231.0-dev.1) (2024-10-29)


### Features

* **YouTube - Hide ads:** Add `Hide player shopping shelf` setting ([320aa48](https://github.com/anddea/revanced-patches/commit/320aa485f917ef612e12b5bca27a307c2961a57c))
* **YouTube - Hide feed components:** Add `Hide floating button` setting ([da4dd43](https://github.com/anddea/revanced-patches/commit/da4dd43bb1b3a493fb1f4480fca2f9471e431437))
* **YouTube - Seekbar components:** Add `Enable high quality thumbnails` setting ([a0476b5](https://github.com/anddea/revanced-patches/commit/a0476b59b5c724cc1da232df0757ee9797edf505))

# [2.230.0](https://github.com/anddea/revanced-patches/compare/v2.229.0...v2.230.0) (2024-10-29)


### Bug Fixes

* **YouTube - Custom branding icon:** Patch failed due to animation files when AFN is selected ([231a468](https://github.com/anddea/revanced-patches/commit/231a4686be7fe5b87690d9cf8c88fae5245971ef))
* **YouTube - Custom Shorts action buttons:** Low icon quality for `Cairo` option on YouTube 18.29.38 ([819189e](https://github.com/anddea/revanced-patches/commit/819189ed9e66e039c540a78c81c84f9b6bf96682))
* **YouTube - Hide feed components:** `Hide carousel shelf` setting sometimes hides the library shelf ([8c3a5d2](https://github.com/anddea/revanced-patches/commit/8c3a5d2fd08cdca5cf66324cc2a44b722e7062cc))
* **YouTube - Hide feed components:** `Hide Latest videos button` setting does not support tablets ([85397f8](https://github.com/anddea/revanced-patches/commit/85397f85d14e86c598f5df95d79cf8de22dfa891))
* **YouTube - Hook YouTube Music actions:** App crashes when first installed ([aee5a18](https://github.com/anddea/revanced-patches/commit/aee5a18b837c2f0d139a4a6f312d9df7f1b6de04))
* **YouTube - Player components:** The `Disable player popup panels` setting disables the engagement panel in Mix playlists on certain YouTube versions ([63c463c](https://github.com/anddea/revanced-patches/commit/63c463ca2bebd43c85e79609275f72bf4176f242))
* **YouTube - Settings:** `Search bar in settings` can't find `RYD` and `SponsorBlock` settings ([ab222a6](https://github.com/anddea/revanced-patches/commit/ab222a672317ec7d00d566b1ca655b7b5c9a78cd))
* **YouTube - Shorts components:** `Hide paused header` setting does not work ([6df82cf](https://github.com/anddea/revanced-patches/commit/6df82cfd72951867babd4e985f51098ff773f310))
* **YouTube - SponsorBlock:** The new segment window never showed up with Bold icons selected due to the missing drag handle ([c736841](https://github.com/anddea/revanced-patches/commit/c736841774e3b527871d6afe4b6d311a2bc2e573))
* **YouTube - Spoof streaming data:** Wrong register used ([ef1908f](https://github.com/anddea/revanced-patches/commit/ef1908ffd3554d787eb4dcc50995e2888a5f3fad))
* **YouTube & YouTube Music - GmsCore support:** Unimplemented service in GmsCore causes memory leak ([cca866b](https://github.com/anddea/revanced-patches/commit/cca866b218749dd55c52b0616c1d015135a44511))
* **YouTube Music - Custom branding icon:** Patch fails on certain versions ([1b8654a](https://github.com/anddea/revanced-patches/commit/1b8654a9779e0c1029da4b25430d6f0ef946f5e4))
* **YouTube Music - Disable Cairo splash animation:** Some versions are recognized as unpatchable even though they can be patched ([1e74ff9](https://github.com/anddea/revanced-patches/commit/1e74ff94811097370e4c0f0d05dc429601e8f05c))
* **YouTube Music - Player components:** `Hide Audio / Video toggle` setting not working in landscape mode ([e171e45](https://github.com/anddea/revanced-patches/commit/e171e452b1bc936079373afcaedeeb7f30394dec))
* **YouTube Music - Player components:** `Remember shuffle state` setting does not remember the correct state ([18482b2](https://github.com/anddea/revanced-patches/commit/18482b2e6b57d2eea95527a05e9d86674446c052))
* **YouTube Music - Player components:** Patches do not apply properly in certain versions ([db80b1d](https://github.com/anddea/revanced-patches/commit/db80b1d0dd30d0f19323541c9018ff5ab62dae2c))
* **YouTube Music - SponsorBlock:**   SponsorBlock does not skip segments at the beginning of a video when in the background ([e895e6f](https://github.com/anddea/revanced-patches/commit/e895e6f5c638df5e2233cc50dc82de9ccfe89df0))
* **YouTube Music - Spoof app version:** ListPreference sometimes selects wrong values ([ca3dba2](https://github.com/anddea/revanced-patches/commit/ca3dba27402448c8a89c3fc3fabb080f8315c303))


### Features

* **Custom branding icon:** Add `MMT Orange`, `MMT Pink`, `MMT Turquoise` ([e203ad1](https://github.com/anddea/revanced-patches/commit/e203ad159e8717a2042a978e1c6cee04fa8ce745))
* **YouTube - Change start page:** Add `Change start page type` setting ([251d5d7](https://github.com/anddea/revanced-patches/commit/251d5d726061aff08ebe190513e10862db7c4856))
* **YouTube - Custom Shorts action buttons:**  Add `Cairo` ([f3b6717](https://github.com/anddea/revanced-patches/commit/f3b67174da909ab07d4b04bef14d5d7ae672cc3b))
* **YouTube - Hide comments components:** Add `Hide highlighted search links` setting ([39ae3b0](https://github.com/anddea/revanced-patches/commit/39ae3b0072b1e2a8716777d146ba0b45ec555c3e))
* **YouTube - Hide feed components:** Add `Hide related videos` setting ([a82c9ba](https://github.com/anddea/revanced-patches/commit/a82c9bac56e875417e8d0632d5e4cb14a3e4c4aa))
* **YouTube - Hide feed components:** Add `Hide UPCOMING video` setting ([ec9d641](https://github.com/anddea/revanced-patches/commit/ec9d6419df2ed3bd13c4171a92216314202802a1))
* **YouTube - Hide feed components:** Remove `Hide UPCOMING video` setting ([55a6953](https://github.com/anddea/revanced-patches/commit/55a695395bff0903d34ca45593d3ff97609fe264))
* **YouTube - Hide player flyout menu:** Add `Hide 1080p Premium menu` setting ([3231f36](https://github.com/anddea/revanced-patches/commit/3231f3614da9a49ae3bdead139849992d6e85c95))
* **YouTube - Navigation bar components:** Add `Hide navigation bar` setting ([5936015](https://github.com/anddea/revanced-patches/commit/593601526bd10a6976d108d1d8689c44cf6331e9))
* **YouTube - Player components:** Add `Sanitize video subtitle` setting ([fc4e293](https://github.com/anddea/revanced-patches/commit/fc4e293afdfef4139ca8a1667c274efd7164ced1))
* **YouTube - Seekbar components:** Add `Disable seekbar chapters` setting ([a297e58](https://github.com/anddea/revanced-patches/commit/a297e58896c6d1bd968d5a33e993c3395321a908))
* **YouTube - Shorts Component:** Add `Disable Like button animation` setting ([f9709d3](https://github.com/anddea/revanced-patches/commit/f9709d3b5661abfe73b0ebc1273e8b521aa695be))
* **YouTube - Shorts components:** Add `Height percentage of empty space` setting ([b214aa5](https://github.com/anddea/revanced-patches/commit/b214aa5a8eed5a5929806f1ddbbd71bfc30effe6))
* **YouTube - Shorts components:** Add `Hide in channel` setting (Hide the Shorts shelf on the channel home tab) ([428616e](https://github.com/anddea/revanced-patches/commit/428616e2f1426e8128afab8f2b684e35cea3f1cb))
* **YouTube - Shorts components:** Add `Hide stickers` setting ([49cf0fd](https://github.com/anddea/revanced-patches/commit/49cf0fd5c1bf1289944b0e5e78444ae9c23ced60))
* **YouTube - Spoof app version:** Add target version `19.13.37 - Restores old style Rolling number animations` ([9d568e0](https://github.com/anddea/revanced-patches/commit/9d568e040bfe7c052e315179793c2f413bed08a7))
* **YouTube - Spoof app version:** Show the dialog when the app is first installed ([9fe964a](https://github.com/anddea/revanced-patches/commit/9fe964a5484b5e9b69b82a9d1128d6f43ed0052f))
* **YouTube - Swipe controls:** Add `Swipe sensitivity` settings ([ef594d0](https://github.com/anddea/revanced-patches/commit/ef594d09621e26a0b4824b7236d8915e0fedf5cf))
* **YouTube - Toolbar components:** Add `Hide YouTube Doodles` setting ([00c6730](https://github.com/anddea/revanced-patches/commit/00c6730ed977274a70bf8cdd75b3d12af6b9f485))
* **YouTube - Visual preferences icons:** Add `RVX Letters` and `RVX Letters Bold` icons for RVX setting ([de30230](https://github.com/anddea/revanced-patches/commit/de30230265b90de1c6ff93c3ec80155381c26ad0))
* **YouTube - Visual preferences icons:** Add `YT Alt` icon for RVX setting ([8bd264e](https://github.com/anddea/revanced-patches/commit/8bd264e783a982fcc6e6270e579b98f033e58c77))
* **YouTube & YouTube Music - GmsCore support:** Add patch option `Disable GmsService Broker` ([b24a63c](https://github.com/anddea/revanced-patches/commit/b24a63c54d946150db3b8181102034d48ed36187))
* **YouTube & YouTube Music - Hide settings menu:** Add switch preferences for each setting entry ([3c9e660](https://github.com/anddea/revanced-patches/commit/3c9e66083aebe89560ded83b36191cf0d73ffc09))
* **YouTube & YouTube Music - Return YouTube Dislike:** Add `Show estimated likes` setting ([00793d8](https://github.com/anddea/revanced-patches/commit/00793d87e1082d0adbf40f38d5cbd7057c68d6c7))
* **YouTube & YouTube Music - Return YouTube Username:** Add `Display format` setting ([aa617ea](https://github.com/anddea/revanced-patches/commit/aa617eaf1beddbabc9239e067027fa76e58378b3))
* **YouTube & YouTube Music:** Add `Return YouTube Username` patch ([3dbe9c4](https://github.com/anddea/revanced-patches/commit/3dbe9c49c984371bf89e8fc13a5acafa0ef83ce2))
* **YouTube Music - Navigation bar components:** Do not use hardcoded color, `Enable black navigation bar` setting is turned off ([2ba1bd5](https://github.com/anddea/revanced-patches/commit/2ba1bd5ee917f8145e207b9194daaa8acfaa839c))
* **YouTube Music - Settings:** Add `Open default app settings` setting ([71b11cf](https://github.com/anddea/revanced-patches/commit/71b11cf0c43439b130cb22331252c5940d9229cb))
* **YouTube Music - Spoof app version:** Add target version `7.16.53` ([f8bf95c](https://github.com/anddea/revanced-patches/commit/f8bf95cc61d79da1241ef76443d5580f347a60f4))
* **YouTube Music - Spoof app version:** App crashes when first installed ([1f36b4e](https://github.com/anddea/revanced-patches/commit/1f36b4e843510e74e52c404beeae193cd314db50))
* **YouTube:** Add `Hide shortcuts` patch ([2435c4f](https://github.com/anddea/revanced-patches/commit/2435c4f781596d0b370e8ca244a30dbdc793c696))
* **YouTube:** Add `Hook YouTube Music actions` patch ([72b61d1](https://github.com/anddea/revanced-patches/commit/72b61d1bc2bac38e38e9ae70a1e7b8a6d0fc03ee))


### Performance Improvements

* **YouTube - GmsCore support:** Improve performance by using hashsets ([1094160](https://github.com/anddea/revanced-patches/commit/10941604fe812b9fa9c965a183426745ed8519f1))

# [2.230.0-dev.6](https://github.com/anddea/revanced-patches/compare/v2.230.0-dev.5...v2.230.0-dev.6) (2024-10-24)


### Bug Fixes

* **YouTube - Hook YouTube Music actions:** App crashes when first installed ([aee5a18](https://github.com/anddea/revanced-patches/commit/aee5a18b837c2f0d139a4a6f312d9df7f1b6de04))
* **YouTube - SponsorBlock:** The new segment window never showed up with Bold icons selected due to the missing drag handle ([c736841](https://github.com/anddea/revanced-patches/commit/c736841774e3b527871d6afe4b6d311a2bc2e573))
* **YouTube - Spoof streaming data:** Wrong register used ([ef1908f](https://github.com/anddea/revanced-patches/commit/ef1908ffd3554d787eb4dcc50995e2888a5f3fad))
* **YouTube & YouTube Music - GmsCore support:** Unimplemented service in GmsCore causes memory leak ([cca866b](https://github.com/anddea/revanced-patches/commit/cca866b218749dd55c52b0616c1d015135a44511))
* **YouTube Music - Custom branding icon:** Patch fails on certain versions ([1b8654a](https://github.com/anddea/revanced-patches/commit/1b8654a9779e0c1029da4b25430d6f0ef946f5e4))


### Features

* **YouTube - Hide comments components:** Add `Hide highlighted search links` setting ([39ae3b0](https://github.com/anddea/revanced-patches/commit/39ae3b0072b1e2a8716777d146ba0b45ec555c3e))
* **YouTube - Hide feed components:** Remove `Hide UPCOMING video` setting ([55a6953](https://github.com/anddea/revanced-patches/commit/55a695395bff0903d34ca45593d3ff97609fe264))
* **YouTube - Player components:** Add `Sanitize video subtitle` setting ([fc4e293](https://github.com/anddea/revanced-patches/commit/fc4e293afdfef4139ca8a1667c274efd7164ced1))
* **YouTube - Shorts components:** Add `Hide in channel` setting (Hide the Shorts shelf on the channel home tab) ([428616e](https://github.com/anddea/revanced-patches/commit/428616e2f1426e8128afab8f2b684e35cea3f1cb))
* **YouTube - Spoof app version:** Show the dialog when the app is first installed ([9fe964a](https://github.com/anddea/revanced-patches/commit/9fe964a5484b5e9b69b82a9d1128d6f43ed0052f))
* **YouTube - Swipe controls:** Add `Swipe sensitivity` settings ([ef594d0](https://github.com/anddea/revanced-patches/commit/ef594d09621e26a0b4824b7236d8915e0fedf5cf))
* **YouTube & YouTube Music - GmsCore support:** Add patch option `Disable GmsService Broker` ([b24a63c](https://github.com/anddea/revanced-patches/commit/b24a63c54d946150db3b8181102034d48ed36187))
* **YouTube & YouTube Music - Return YouTube Username:** Add `Display format` setting ([aa617ea](https://github.com/anddea/revanced-patches/commit/aa617eaf1beddbabc9239e067027fa76e58378b3))
* **YouTube Music - Navigation bar components:** Do not use hardcoded color, `Enable black navigation bar` setting is turned off ([2ba1bd5](https://github.com/anddea/revanced-patches/commit/2ba1bd5ee917f8145e207b9194daaa8acfaa839c))
* **YouTube Music - Spoof app version:** App crashes when first installed ([1f36b4e](https://github.com/anddea/revanced-patches/commit/1f36b4e843510e74e52c404beeae193cd314db50))


### Performance Improvements

* **YouTube - GmsCore support:** Improve performance by using hashsets ([1094160](https://github.com/anddea/revanced-patches/commit/10941604fe812b9fa9c965a183426745ed8519f1))

# [2.230.0-dev.5](https://github.com/anddea/revanced-patches/compare/v2.230.0-dev.4...v2.230.0-dev.5) (2024-10-16)


### Bug Fixes

* **YouTube - Custom Shorts action buttons:** Low icon quality for `Cairo` option on YouTube 18.29.38 ([819189e](https://github.com/anddea/revanced-patches/commit/819189ed9e66e039c540a78c81c84f9b6bf96682))
* **YouTube Music - Player components:** `Hide Audio / Video toggle` setting not working in landscape mode ([e171e45](https://github.com/anddea/revanced-patches/commit/e171e452b1bc936079373afcaedeeb7f30394dec))
* **YouTube Music - Player components:** Patches do not apply properly in certain versions ([db80b1d](https://github.com/anddea/revanced-patches/commit/db80b1d0dd30d0f19323541c9018ff5ab62dae2c))
* **YouTube Music - Spoof app version:** ListPreference sometimes selects wrong values ([ca3dba2](https://github.com/anddea/revanced-patches/commit/ca3dba27402448c8a89c3fc3fabb080f8315c303))


### Features

* **YouTube - Hide player flyout menu:** Add `Hide 1080p Premium menu` setting ([3231f36](https://github.com/anddea/revanced-patches/commit/3231f3614da9a49ae3bdead139849992d6e85c95))
* **YouTube - Seekbar components:** Add `Disable seekbar chapters` setting ([a297e58](https://github.com/anddea/revanced-patches/commit/a297e58896c6d1bd968d5a33e993c3395321a908))
* **YouTube - Spoof app version:** Add target version `19.13.37 - Restores old style Rolling number animations` ([9d568e0](https://github.com/anddea/revanced-patches/commit/9d568e040bfe7c052e315179793c2f413bed08a7))
* **YouTube - Toolbar components:** Add `Hide YouTube Doodles` setting ([00c6730](https://github.com/anddea/revanced-patches/commit/00c6730ed977274a70bf8cdd75b3d12af6b9f485))
* **YouTube & YouTube Music - Hide settings menu:** Add switch preferences for each setting entry ([3c9e660](https://github.com/anddea/revanced-patches/commit/3c9e66083aebe89560ded83b36191cf0d73ffc09))
* **YouTube & YouTube Music - Return YouTube Dislike:** Add `Show estimated likes` setting ([00793d8](https://github.com/anddea/revanced-patches/commit/00793d87e1082d0adbf40f38d5cbd7057c68d6c7))
* **YouTube & YouTube Music:** Add `Return YouTube Username` patch ([3dbe9c4](https://github.com/anddea/revanced-patches/commit/3dbe9c49c984371bf89e8fc13a5acafa0ef83ce2))

# [2.230.0-dev.4](https://github.com/anddea/revanced-patches/compare/v2.230.0-dev.3...v2.230.0-dev.4) (2024-10-04)


### Bug Fixes

* **YouTube - Hide feed components:** `Hide Latest videos button` setting does not support tablets ([85397f8](https://github.com/anddea/revanced-patches/commit/85397f85d14e86c598f5df95d79cf8de22dfa891))
* **YouTube - Shorts components:** `Hide paused header` setting does not work ([6df82cf](https://github.com/anddea/revanced-patches/commit/6df82cfd72951867babd4e985f51098ff773f310))


### Features

* **YouTube - Visual preferences icons:** Add `RVX Letters` and `RVX Letters Bold` icons for RVX setting ([de30230](https://github.com/anddea/revanced-patches/commit/de30230265b90de1c6ff93c3ec80155381c26ad0))
* **YouTube Music - Spoof app version:** Add target version `7.16.53` ([f8bf95c](https://github.com/anddea/revanced-patches/commit/f8bf95cc61d79da1241ef76443d5580f347a60f4))

# [2.230.0-dev.3](https://github.com/anddea/revanced-patches/compare/v2.230.0-dev.2...v2.230.0-dev.3) (2024-10-02)


### Features

* **YouTube - Visual preferences icons:** Add `YT Alt` icon for RVX setting ([8bd264e](https://github.com/anddea/revanced-patches/commit/8bd264e783a982fcc6e6270e579b98f033e58c77))

# [2.230.0-dev.2](https://github.com/anddea/revanced-patches/compare/v2.230.0-dev.1...v2.230.0-dev.2) (2024-10-01)


### Bug Fixes

* **YouTube - Custom branding icon:** Patch failed due to animation files when AFN is selected ([231a468](https://github.com/anddea/revanced-patches/commit/231a4686be7fe5b87690d9cf8c88fae5245971ef))

# [2.230.0-dev.1](https://github.com/anddea/revanced-patches/compare/v2.229.0...v2.230.0-dev.1) (2024-09-30)


### Bug Fixes

* **YouTube - Hide feed components:** `Hide carousel shelf` setting sometimes hides the library shelf ([8c3a5d2](https://github.com/anddea/revanced-patches/commit/8c3a5d2fd08cdca5cf66324cc2a44b722e7062cc))
* **YouTube - Player components:** The `Disable player popup panels` setting disables the engagement panel in Mix playlists on certain YouTube versions ([63c463c](https://github.com/anddea/revanced-patches/commit/63c463ca2bebd43c85e79609275f72bf4176f242))
* **YouTube - Settings:** `Search bar in settings` can't find `RYD` and `SponsorBlock` settings ([ab222a6](https://github.com/anddea/revanced-patches/commit/ab222a672317ec7d00d566b1ca655b7b5c9a78cd))
* **YouTube Music - Disable Cairo splash animation:** Some versions are recognized as unpatchable even though they can be patched ([1e74ff9](https://github.com/anddea/revanced-patches/commit/1e74ff94811097370e4c0f0d05dc429601e8f05c))
* **YouTube Music - Player components:** `Remember shuffle state` setting does not remember the correct state ([18482b2](https://github.com/anddea/revanced-patches/commit/18482b2e6b57d2eea95527a05e9d86674446c052))
* **YouTube Music - SponsorBlock:**   SponsorBlock does not skip segments at the beginning of a video when in the background ([e895e6f](https://github.com/anddea/revanced-patches/commit/e895e6f5c638df5e2233cc50dc82de9ccfe89df0))


### Features

* **Custom branding icon:** Add `MMT Orange`, `MMT Pink`, `MMT Turquoise` ([e203ad1](https://github.com/anddea/revanced-patches/commit/e203ad159e8717a2042a978e1c6cee04fa8ce745))
* **YouTube - Change start page:** Add `Change start page type` setting ([251d5d7](https://github.com/anddea/revanced-patches/commit/251d5d726061aff08ebe190513e10862db7c4856))
* **YouTube - Custom Shorts action buttons:**  Add `Cairo` ([f3b6717](https://github.com/anddea/revanced-patches/commit/f3b67174da909ab07d4b04bef14d5d7ae672cc3b))
* **YouTube - Hide feed components:** Add `Hide related videos` setting ([a82c9ba](https://github.com/anddea/revanced-patches/commit/a82c9bac56e875417e8d0632d5e4cb14a3e4c4aa))
* **YouTube - Hide feed components:** Add `Hide UPCOMING video` setting ([ec9d641](https://github.com/anddea/revanced-patches/commit/ec9d6419df2ed3bd13c4171a92216314202802a1))
* **YouTube - Navigation bar components:** Add `Hide navigation bar` setting ([5936015](https://github.com/anddea/revanced-patches/commit/593601526bd10a6976d108d1d8689c44cf6331e9))
* **YouTube - Shorts Component:** Add `Disable Like button animation` setting ([f9709d3](https://github.com/anddea/revanced-patches/commit/f9709d3b5661abfe73b0ebc1273e8b521aa695be))
* **YouTube - Shorts components:** Add `Height percentage of empty space` setting ([b214aa5](https://github.com/anddea/revanced-patches/commit/b214aa5a8eed5a5929806f1ddbbd71bfc30effe6))
* **YouTube - Shorts components:** Add `Hide stickers` setting ([49cf0fd](https://github.com/anddea/revanced-patches/commit/49cf0fd5c1bf1289944b0e5e78444ae9c23ced60))
* **YouTube Music - Settings:** Add `Open default app settings` setting ([71b11cf](https://github.com/anddea/revanced-patches/commit/71b11cf0c43439b130cb22331252c5940d9229cb))
* **YouTube:** Add `Hide shortcuts` patch ([2435c4f](https://github.com/anddea/revanced-patches/commit/2435c4f781596d0b370e8ca244a30dbdc793c696))
* **YouTube:** Add `Hook YouTube Music actions` patch ([72b61d1](https://github.com/anddea/revanced-patches/commit/72b61d1bc2bac38e38e9ae70a1e7b8a6d0fc03ee))

# [2.229.0](https://github.com/anddea/revanced-patches/compare/v2.228.0...v2.229.0) (2024-09-30)


### Bug Fixes

* Revert bump dependencies ([d8f988b](https://github.com/anddea/revanced-patches/commit/d8f988bd955f31bd6c4874454585a32d666f942e))
* **YouTube - Disable force auto captions:** Patch doesn't work with Shorts ([a01edc8](https://github.com/anddea/revanced-patches/commit/a01edc84ef41134f5b63b9c84e36ecf20b37bd36))
* **YouTube Music - Disable auto captions:** Captions cannot be changed when `Disable forced auto captions` is turned on ([ec8d633](https://github.com/anddea/revanced-patches/commit/ec8d63331c5701979f89be90cf5cdfb746e02905))
* **YouTube Music - GmsCore support:** Can't share Stories to Facebook, Instagram and Snapchat ([01ec72a](https://github.com/anddea/revanced-patches/commit/01ec72a993391d31be06783d2a11a787412dc245))
* **YouTube Music - SponsorBlock:** SponsorBlock segments at the end of a song cause the player to get stuck ([d986a01](https://github.com/anddea/revanced-patches/commit/d986a0166eb925ec334afdf68dee706e8a3337f6))
* **YouTube Music:** Patch failed because of some missing strings ([29a3874](https://github.com/anddea/revanced-patches/commit/29a38742cd8a72357c2a4f2de42e97effbd11e23))


### Features

* **Hide ads:** Remove `Close fullscreen ads` setting ([5dc3f7a](https://github.com/anddea/revanced-patches/commit/5dc3f7a4a8d80140fcef4d2a89b8ae101e3441b7))
* **YouTube - Custom branding icon:** New themed icon for `Xisr Yellow` ([#831](https://github.com/anddea/revanced-patches/issues/831)) ([ac08786](https://github.com/anddea/revanced-patches/commit/ac08786e3248f8d8a994b3941237e515396fd578))
* **YouTube - Hide ads:** Add `Hide promotion alert banner` setting ([2350d94](https://github.com/anddea/revanced-patches/commit/2350d94136b22403b7aecc6aa91d6db687bb7d4b))
* **YouTube - Hide feed components:** Add `Hide expandable shelves` setting ([482d48d](https://github.com/anddea/revanced-patches/commit/482d48d6a495302c14be0926e753548901bd0358))
* **YouTube - Hide feed components:** Selectively hide video by views for Home / Subscription / Search ([c842248](https://github.com/anddea/revanced-patches/commit/c842248e074399350ea73c1067bf1d5bc1f6da42))
* **YouTube - Hide player flyout menu:** Restore `Hide Ambient mode menu` setting ([d99bdef](https://github.com/anddea/revanced-patches/commit/d99bdefeb4ef477c5277b00d2c64497858604b68))
* **YouTube - Overlay buttons:** Add an option to select a different downloader on long press ([6f47b80](https://github.com/anddea/revanced-patches/commit/6f47b80d89abf9ce4b786a9eb7fa3f8db7257edc))
* **YouTube - Player components:** Add `Disable switch mix playlists` setting ([5d8650f](https://github.com/anddea/revanced-patches/commit/5d8650f14d8935ecaf670689e4c8f24042022dc1))
* **YouTube - Seekbar components:** Add patch options to set Cairo seekbar colors ([b956855](https://github.com/anddea/revanced-patches/commit/b956855183f3f6c85a41e0d3812da6ff71ec8157))
* **YouTube - SponsorBlock:** Add patch option to select new segment window alignment ([28fc1d5](https://github.com/anddea/revanced-patches/commit/28fc1d5527181a123129439a3384335a28c98346))
* **YouTube - SponsorBlock:** Make new segment window draggable ([fd5b5e6](https://github.com/anddea/revanced-patches/commit/fd5b5e68a3dde895baa212e805293f0e3f57a1b6))
* **YouTube - Video playback:** Add `Disable playback speed for music` setting ([b77e952](https://github.com/anddea/revanced-patches/commit/b77e9524ef4d8ab6d573e77c516a596ad5ac4652))
* **YouTube - Video playback:** Add `Disable VP9 codec` setting ([559236b](https://github.com/anddea/revanced-patches/commit/559236b9681b24c22901c4a7b1d8df7c2e48de7e))
* **YouTube Music - Custom branding icon:** Add patch option `RestoreOldSplashIcon` ([e272302](https://github.com/anddea/revanced-patches/commit/e27230246fdf82a35fe035f57a3cc02c16b75664))
* **YouTube Music - Custom branding icon:** Update monochrome icon for `afn_red` & `afn_blue` ([88c4da1](https://github.com/anddea/revanced-patches/commit/88c4da1306a99d919ad3b092de937a8800d8c317))
* **YouTube Music - Hide ads:** Add `Hide promotion alert banner` setting ([ca6263c](https://github.com/anddea/revanced-patches/commit/ca6263c18f823507c55d77e15a1aeb268ab90352))
* **YouTube Music:** Add support version `6.20.51` ([6d89cb0](https://github.com/anddea/revanced-patches/commit/6d89cb09228a5dd30bdc00caa040361c84a48032))
* **YouTube Music:** Add support versions `7.16.53` ~ `7.17.51` ([390cabe](https://github.com/anddea/revanced-patches/commit/390cabeff02871b89cd3440de148a82008235f08))
* **YouTube Music:** Drop support version `7.17.51` ([f49cd50](https://github.com/anddea/revanced-patches/commit/f49cd5068b6bf6827353d5c11c9b1e05eaf5f776))
* **YouTube Music:** Rename `Enable Cairo splash animation` to `Disable Cairo splash animation` ([37373c9](https://github.com/anddea/revanced-patches/commit/37373c95f571545e220f125ea8645ade3459e045))

# [2.229.0-dev.7](https://github.com/anddea/revanced-patches/compare/v2.229.0-dev.6...v2.229.0-dev.7) (2024-09-19)


### Features

* **YouTube - SponsorBlock:** Add patch option to select new segment window alignment ([28fc1d5](https://github.com/anddea/revanced-patches/commit/28fc1d5527181a123129439a3384335a28c98346))

# [2.229.0-dev.6](https://github.com/anddea/revanced-patches/compare/v2.229.0-dev.5...v2.229.0-dev.6) (2024-09-17)


### Features

* **YouTube - Custom branding icon:** New themed icon for `Xisr Yellow` ([#831](https://github.com/anddea/revanced-patches/issues/831)) ([ac08786](https://github.com/anddea/revanced-patches/commit/ac08786e3248f8d8a994b3941237e515396fd578))
* **YouTube - Seekbar components:** Add patch options to set Cairo seekbar colors ([b956855](https://github.com/anddea/revanced-patches/commit/b956855183f3f6c85a41e0d3812da6ff71ec8157))
* **YouTube - SponsorBlock:** Make new segment window draggable ([fd5b5e6](https://github.com/anddea/revanced-patches/commit/fd5b5e68a3dde895baa212e805293f0e3f57a1b6))

# [2.229.0-dev.5](https://github.com/anddea/revanced-patches/compare/v2.229.0-dev.4...v2.229.0-dev.5) (2024-09-16)


### Bug Fixes

* **YouTube Music - Disable auto captions:** Captions cannot be changed when `Disable forced auto captions` is turned on ([ec8d633](https://github.com/anddea/revanced-patches/commit/ec8d63331c5701979f89be90cf5cdfb746e02905))
* **YouTube Music - GmsCore support:** Can't share Stories to Facebook, Instagram and Snapchat ([01ec72a](https://github.com/anddea/revanced-patches/commit/01ec72a993391d31be06783d2a11a787412dc245))


### Features

* **Hide ads:** Remove `Close fullscreen ads` setting ([5dc3f7a](https://github.com/anddea/revanced-patches/commit/5dc3f7a4a8d80140fcef4d2a89b8ae101e3441b7))
* **YouTube - Hide feed components:** Add `Hide expandable shelves` setting ([482d48d](https://github.com/anddea/revanced-patches/commit/482d48d6a495302c14be0926e753548901bd0358))
* **YouTube - Hide feed components:** Selectively hide video by views for Home / Subscription / Search ([c842248](https://github.com/anddea/revanced-patches/commit/c842248e074399350ea73c1067bf1d5bc1f6da42))
* **YouTube - Video playback:** Add `Disable VP9 codec` setting ([559236b](https://github.com/anddea/revanced-patches/commit/559236b9681b24c22901c4a7b1d8df7c2e48de7e))
* **YouTube Music - Custom branding icon:** Update monochrome icon for `afn_red` & `afn_blue` ([88c4da1](https://github.com/anddea/revanced-patches/commit/88c4da1306a99d919ad3b092de937a8800d8c317))
* **YouTube Music:** Add support version `6.20.51` ([6d89cb0](https://github.com/anddea/revanced-patches/commit/6d89cb09228a5dd30bdc00caa040361c84a48032))
* **YouTube Music:** Drop support version `7.17.51` ([f49cd50](https://github.com/anddea/revanced-patches/commit/f49cd5068b6bf6827353d5c11c9b1e05eaf5f776))

# [2.229.0-dev.4](https://github.com/anddea/revanced-patches/compare/v2.229.0-dev.3...v2.229.0-dev.4) (2024-09-09)


### Features

* **YouTube - Overlay buttons:** Add an option to select a different downloader on long press ([6f47b80](https://github.com/anddea/revanced-patches/commit/6f47b80d89abf9ce4b786a9eb7fa3f8db7257edc))
* **YouTube Music - Custom branding icon:** Add patch option `RestoreOldSplashIcon` ([e272302](https://github.com/anddea/revanced-patches/commit/e27230246fdf82a35fe035f57a3cc02c16b75664))
* **YouTube Music:** Rename `Enable Cairo splash animation` to `Disable Cairo splash animation` ([37373c9](https://github.com/anddea/revanced-patches/commit/37373c95f571545e220f125ea8645ade3459e045))

# [2.229.0-dev.3](https://github.com/anddea/revanced-patches/compare/v2.229.0-dev.2...v2.229.0-dev.3) (2024-09-06)


### Bug Fixes

* **YouTube Music:** Patch failed because of some missing strings ([29a3874](https://github.com/anddea/revanced-patches/commit/29a38742cd8a72357c2a4f2de42e97effbd11e23))

# [2.229.0-dev.2](https://github.com/anddea/revanced-patches/compare/v2.229.0-dev.1...v2.229.0-dev.2) (2024-09-06)


### Bug Fixes

* Revert bump dependencies ([d8f988b](https://github.com/anddea/revanced-patches/commit/d8f988bd955f31bd6c4874454585a32d666f942e))

# [2.229.0-dev.1](https://github.com/anddea/revanced-patches/compare/v2.228.0...v2.229.0-dev.1) (2024-09-06)


### Bug Fixes

* **YouTube - Disable force auto captions:** Patch doesn't work with Shorts ([a01edc8](https://github.com/anddea/revanced-patches/commit/a01edc84ef41134f5b63b9c84e36ecf20b37bd36))
* **YouTube Music - SponsorBlock:** SponsorBlock segments at the end of a song cause the player to get stuck ([d986a01](https://github.com/anddea/revanced-patches/commit/d986a0166eb925ec334afdf68dee706e8a3337f6))


### Features

* **YouTube - Hide ads:** Add `Hide promotion alert banner` setting ([2350d94](https://github.com/anddea/revanced-patches/commit/2350d94136b22403b7aecc6aa91d6db687bb7d4b))
* **YouTube - Hide player flyout menu:** Restore `Hide Ambient mode menu` setting ([d99bdef](https://github.com/anddea/revanced-patches/commit/d99bdefeb4ef477c5277b00d2c64497858604b68))
* **YouTube - Player components:** Add `Disable switch mix playlists` setting ([5d8650f](https://github.com/anddea/revanced-patches/commit/5d8650f14d8935ecaf670689e4c8f24042022dc1))
* **YouTube - Video playback:** Add `Disable playback speed for music` setting ([b77e952](https://github.com/anddea/revanced-patches/commit/b77e9524ef4d8ab6d573e77c516a596ad5ac4652))
* **YouTube Music - Hide ads:** Add `Hide promotion alert banner` setting ([ca6263c](https://github.com/anddea/revanced-patches/commit/ca6263c18f823507c55d77e15a1aeb268ab90352))
* **YouTube Music:** Add support versions `7.16.53` ~ `7.17.51` ([390cabe](https://github.com/anddea/revanced-patches/commit/390cabeff02871b89cd3440de148a82008235f08))

# [2.228.0](https://github.com/anddea/revanced-patches/compare/v2.227.0...v2.228.0) (2024-09-05)


### Bug Fixes

* **YouTube - Client spoof:** Some side effects of iOS client ([823711e](https://github.com/anddea/revanced-patches/commit/823711e84bc95b88faa620690ee0fb0960b93808))
* **YouTube - Custom branding icon:** Patch failed for some icons ([97bc461](https://github.com/anddea/revanced-patches/commit/97bc461be57e5ed4f37dd56b3df19cfb933b4d39))
* **YouTube - Custom branding:** Fix patch error regarding `Xisr Yellow` ([dae0a79](https://github.com/anddea/revanced-patches/commit/dae0a793acd2c50e8bda2c8809d3e377101d8c41))
* **YouTube - Custom Branding:** Fixed broken splash animation for `Xisr Yellow` ([#758](https://github.com/anddea/revanced-patches/issues/758)) ([b5ea4b1](https://github.com/anddea/revanced-patches/commit/b5ea4b1f41a43d8ab473bea0212d7f42564dd5b5))
* **YouTube - Disable auto captions:** Turning on `Disable forced auto captions` will disable subtitles ([f4dc6d3](https://github.com/anddea/revanced-patches/commit/f4dc6d39b75a61ae954cc7657551535499826f5f))
* **YouTube - Hide feed components:** Sometimes `Hide carousel shelf` setting doesn't work ([f53ce46](https://github.com/anddea/revanced-patches/commit/f53ce46c1461ac8699af767f03f92a20e7c1ed65))
* **YouTube - Hook download actions:** `Override playlist download button` setting does not work in `Download playlist` menu of flyout panel ([2c4d8c3](https://github.com/anddea/revanced-patches/commit/2c4d8c315cae4339331398f708362c4c4e8343fa))
* **YouTube - Hook download actions:** Video download button was not responding ([fa53ea5](https://github.com/anddea/revanced-patches/commit/fa53ea58b6011eb0627d48f6f8bc85d9092b26f3))
* **YouTube - Overlay buttons:** `Always repeat` button doesn't work when the video is minimized ([e03741f](https://github.com/anddea/revanced-patches/commit/e03741f0ac8073186f993a76495ccc86bde1a092))
* **YouTube - Overlay buttons:** Removed unused `Experimental flags` section ([d96ee79](https://github.com/anddea/revanced-patches/commit/d96ee7945b5f97b3e3d4fe94ff5a32f0ec75c8c7))
* **YouTube - Settings:** Update default values for "Hide low views video", "Spoof streaming data" and BottomMargin of "Overlay buttons" ([9bb8ceb](https://github.com/anddea/revanced-patches/commit/9bb8ceb65d4b43e707e7aec8d37b92190df3cbbf))
* **YouTube - SponsorBlock:** Improve create segment manual seek accuracy ([f0cefa8](https://github.com/anddea/revanced-patches/commit/f0cefa85a4288bda0e3f7324629f1c2a0bcc7839))
* **YouTube - Spoof client:** Change default values ([b60c09a](https://github.com/anddea/revanced-patches/commit/b60c09afb2f7d6faa899cc0dee8e063989d25a90))
* **YouTube - Spoof client:** Fix background playback issue with livestream on iOS clients ([0ef9a65](https://github.com/anddea/revanced-patches/commit/0ef9a655ce4a5f4ba5cd72ff3138b7e7d03b2613))
* **YouTube - Spoof client:** Partial fix for watch history issue of brand accounts on iOS clients ([2294ffb](https://github.com/anddea/revanced-patches/commit/2294ffb1640661e4421887eef8b3bd6ddff49fc1))
* **YouTube - Spoof streaming data:** App crashes when loading ads in Shorts ([e3e6a31](https://github.com/anddea/revanced-patches/commit/e3e6a311299d9496e95818a69e7b4867f7da07d9))
* **YouTube - Spoof streaming data:** Display spoofing side effects option ([7fcced7](https://github.com/anddea/revanced-patches/commit/7fcced78cbe85caa898b94b27b5ad151c5ff6e26))
* **YouTube - Toolbar components:** Turning on the `Hide voice search button` setting makes the margin of the searchbar 0 ([ca02dba](https://github.com/anddea/revanced-patches/commit/ca02dba30710decc4ddea07318e72a9966124665))
* **YouTube - Translations:** Fix `Italian` translations ([#796](https://github.com/anddea/revanced-patches/issues/796)) ([66f0d1b](https://github.com/anddea/revanced-patches/commit/66f0d1bfd839c0f597e577856bc9e2537ae2e9a3))
* **YouTube - Translations:** Update Italian translation ([936c740](https://github.com/anddea/revanced-patches/commit/936c74067d896cc779fc15eec61116eb20862f09))
* **YouTube - Video information:** App crash when casting ([ea08ad8](https://github.com/anddea/revanced-patches/commit/ea08ad8845a6b32b1a47995ed607e952c30630a5))
* **YouTube - Video playback:** Update the option to disable toasts when changing the default values ([4d69bbb](https://github.com/anddea/revanced-patches/commit/4d69bbb6cced058650f7917bb1c74db3be90f2fa))
* **YouTube Music - GmsCore support:** `Open GmsCore` setting is not added if user only includes `GmsCore support` patch ([697ef75](https://github.com/anddea/revanced-patches/commit/697ef758c940c7d6e6fc2c3fe0ced98234807e77))
* **YouTube Music - GmsCore support:** YT Music crashes when using the `Open GmsCore` setting ([ea869f4](https://github.com/anddea/revanced-patches/commit/ea869f477841aa74bcab62d73674ecea7ae11519))
* **YouTube Music - Sanitize sharing links:** Tracking parameters are not removed from the system share panel ([5774c2d](https://github.com/anddea/revanced-patches/commit/5774c2d3d98781a6ba871f39383ee56f82eb3fbe))
* **YouTube:** `Overlay buttons` patch fails ([09c8cc5](https://github.com/anddea/revanced-patches/commit/09c8cc5e3d2f315ce1d5182341ea7ff34633495d))


### Features

* **Custom Branding Icons:** Change default icon to `Revancify Yellow` ([#752](https://github.com/anddea/revanced-patches/issues/752)) ([60163db](https://github.com/anddea/revanced-patches/commit/60163dbde9d90035763ed66827515485393e6b4d))
* Merge RVX v4.12.1-dev.1 ([#791](https://github.com/anddea/revanced-patches/issues/791)) ([de1ddcf](https://github.com/anddea/revanced-patches/commit/de1ddcfe050660c044f68e2610590d94eff45b10))
* Merge v4.13.1-dev.3 ([59f0424](https://github.com/anddea/revanced-patches/commit/59f0424e8b43833e4728b570b88c2f1aef1d8926))
* **YouTube - Default Quality & Speed:** Add an option to disable toasts when changing the default values ([cc95f31](https://github.com/anddea/revanced-patches/commit/cc95f316485fe1759621b37471980c0ffe14d7cd))
* **YouTube - Description components:** Add `Hide Contents section` setting ([e8358ff](https://github.com/anddea/revanced-patches/commit/e8358ffc680693e2923e3c03933b9fcfb0874eb7))
* **YouTube - Download Playlist Button:** Add playlist download button ([#761](https://github.com/anddea/revanced-patches/issues/761)) ([449d45a](https://github.com/anddea/revanced-patches/commit/449d45aaff4be67937a89c177f3e6ee8b8e5d489))
* **YouTube - Hide feed components:** Add syntax to match whole keywords and not substrings ([8ac266d](https://github.com/anddea/revanced-patches/commit/8ac266dd7679bd69af8f95faf816c6bdcc8b2e71))
* **YouTube - Hide player flyout menu:** Remove `Hide Ambient mode menu` setting ([62f94f5](https://github.com/anddea/revanced-patches/commit/62f94f50b03dd1dc3b99116f31089c91b65c23e9))
* **YouTube - Hook download actions:** Add package field in `Hook download actions` patch ([d32838a](https://github.com/anddea/revanced-patches/commit/d32838acf3f36bd01e5745516c993d9c69014b87))
* **YouTube - Overlay buttons:** Add `Collapse` button and update thin-type overlay button icons ([ac90242](https://github.com/anddea/revanced-patches/commit/ac902425787b1d5786f4b6034ca1185e4074d0ba))
* **YouTube - Overlay buttons:** Add patch option `Change top buttons` ([504a1fe](https://github.com/anddea/revanced-patches/commit/504a1fe46ae97b7b328c4245941c69be698bb4f3))
* **YouTube - Player components:** Add `Hide zoom overlay` setting ([00640e6](https://github.com/anddea/revanced-patches/commit/00640e661753802439dfba65827307e7e703fb14))
* **YouTube - Settings:** Show categories while searching settings ([177b016](https://github.com/anddea/revanced-patches/commit/177b016c5918ebe3778135c6eab235e7841ebb65))
* **YouTube - Shorts components:** Add `Hide Use this sound button` setting ([aec5326](https://github.com/anddea/revanced-patches/commit/aec5326712262a8a16545a0ef1621a7c77eaa243))
* **YouTube - Shorts components:** Add settings - `Hide floating button`, `Hide Trends button`, `Hide Use template button` ([b9f0bd8](https://github.com/anddea/revanced-patches/commit/b9f0bd8ee2b714f9b3219edcff2b7abc50efb7af))
* **YouTube - Shorts components:** Clarify the description of some settings ([53b690c](https://github.com/anddea/revanced-patches/commit/53b690ca1ea02106e273ccd616dd163f8a2189e6))
* **YouTube - Shorts components:** Move `Change Shorts repeat state` setting to `Experimental Flags` ([112060a](https://github.com/anddea/revanced-patches/commit/112060a75316b293671f1cec07730d7a05ad3a33))
* **YouTube - Spoof client:** Allow forcing AVC codec with iOS ([beb94d1](https://github.com/anddea/revanced-patches/commit/beb94d1d5cecf039c2ede7cdf2c8199a5739b0b9))
* **YouTube & Music - Custom branding icon:** Rename `Revancify Yellow` To `Xisr Yellow` ([#756](https://github.com/anddea/revanced-patches/issues/756)) ([26d7deb](https://github.com/anddea/revanced-patches/commit/26d7debb8d40013b65b66ac1d56f13c01755ea23))
* **YouTube & Music - Custom branding icon:** Update `Xisr Yellow` icon ([#755](https://github.com/anddea/revanced-patches/issues/755)) ([c1dfd1f](https://github.com/anddea/revanced-patches/commit/c1dfd1f20b777828f57c69bebb9d1f85190f8c7c))
* **YouTube Music - Hide layout components:** Add `Hide settings menu` setting ([78b61dc](https://github.com/anddea/revanced-patches/commit/78b61dc799c4a3106a6800b176f464b8465b27d7))
* **YouTube Music - Player components:** Add settings `Disable miniplayer gesture`, `Disable player gesture` ([0bf84f9](https://github.com/anddea/revanced-patches/commit/0bf84f9d4cf3cad63b4cb6adbac1334be966e5ed))
* **YouTube Music - Video playback:** Add an option to disable toasts when changing the default values ([a663655](https://github.com/anddea/revanced-patches/commit/a66365558a0fb489842bdd73324df798c090549b))
* **YouTube Music:** Add `Change share sheet` patch ([f4ebfff](https://github.com/anddea/revanced-patches/commit/f4ebfffa3dbd7fe5947b4d7e77ee80bbaf70a627))
* **YouTube Music:** Add support version `7.10.52` ([a842d17](https://github.com/anddea/revanced-patches/commit/a842d1743d13dac33db8ba0179f18289b4a8a742))
* **YouTube Music:** Add support version `7.11.51` ~ `7.12.51` ([b8a62ae](https://github.com/anddea/revanced-patches/commit/b8a62aeb0528f5ef513330ae5ef1790ffe4cd920))
* **YouTube Music:** Add support version `7.12.52` ~ `7.13.52` ([4670f1d](https://github.com/anddea/revanced-patches/commit/4670f1d040dcf71376b5870b4330052800fadbd7))
* **YouTube Music:** Add support versions `7.15.52` ~ `7.16.52` ([26ff170](https://github.com/anddea/revanced-patches/commit/26ff170d3acb87a2348f2b3e646bc8afc9936185))
* **YouTube:** Add `Change share sheet` patch ([af81ee7](https://github.com/anddea/revanced-patches/commit/af81ee72b1c4e5d2d86753d833e038ce99ae55de))
* **YouTube:** Add `Spoof streaming data` patch ([a792753](https://github.com/anddea/revanced-patches/commit/a792753b2bec84790ee4023c8572f712415097e2))
* **YouTube:** Add `Watch history` patch ([f1fd6e6](https://github.com/anddea/revanced-patches/commit/f1fd6e68f19d9c6ba45efc081e7ac50d42ef8529))
* **YouTube:** Remove `Spoof client` patch ([4c7538e](https://github.com/anddea/revanced-patches/commit/4c7538e921d1c6afef7e4eeb19c2ac1bae9b86d5))

# [2.228.0-dev.15](https://github.com/anddea/revanced-patches/compare/v2.228.0-dev.14...v2.228.0-dev.15) (2024-09-03)


### Features

* **YouTube - Settings:** Show categories while searching settings ([177b016](https://github.com/anddea/revanced-patches/commit/177b016c5918ebe3778135c6eab235e7841ebb65))

# [2.228.0-dev.14](https://github.com/anddea/revanced-patches/compare/v2.228.0-dev.13...v2.228.0-dev.14) (2024-09-02)


### Bug Fixes

* **YouTube - Settings:** Update default values for "Hide low views video", "Spoof streaming data" and BottomMargin of "Overlay buttons" ([9bb8ceb](https://github.com/anddea/revanced-patches/commit/9bb8ceb65d4b43e707e7aec8d37b92190df3cbbf))
* **YouTube - Spoof streaming data:** Display spoofing side effects option ([7fcced7](https://github.com/anddea/revanced-patches/commit/7fcced78cbe85caa898b94b27b5ad151c5ff6e26))

# [2.228.0-dev.13](https://github.com/anddea/revanced-patches/compare/v2.228.0-dev.12...v2.228.0-dev.13) (2024-09-01)


### Bug Fixes

* **YouTube - Spoof streaming data:** App crashes when loading ads in Shorts ([e3e6a31](https://github.com/anddea/revanced-patches/commit/e3e6a311299d9496e95818a69e7b4867f7da07d9))
* **YouTube - Video playback:** Update the option to disable toasts when changing the default values ([4d69bbb](https://github.com/anddea/revanced-patches/commit/4d69bbb6cced058650f7917bb1c74db3be90f2fa))
* **YouTube Music - GmsCore support:** `Open GmsCore` setting is not added if user only includes `GmsCore support` patch ([697ef75](https://github.com/anddea/revanced-patches/commit/697ef758c940c7d6e6fc2c3fe0ced98234807e77))
* **YouTube Music - GmsCore support:** YT Music crashes when using the `Open GmsCore` setting ([ea869f4](https://github.com/anddea/revanced-patches/commit/ea869f477841aa74bcab62d73674ecea7ae11519))


### Features

* Merge v4.13.1-dev.3 ([59f0424](https://github.com/anddea/revanced-patches/commit/59f0424e8b43833e4728b570b88c2f1aef1d8926))
* **YouTube - Hide feed components:** Add syntax to match whole keywords and not substrings ([8ac266d](https://github.com/anddea/revanced-patches/commit/8ac266dd7679bd69af8f95faf816c6bdcc8b2e71))
* **YouTube - Hide player flyout menu:** Remove `Hide Ambient mode menu` setting ([62f94f5](https://github.com/anddea/revanced-patches/commit/62f94f50b03dd1dc3b99116f31089c91b65c23e9))
* **YouTube - Overlay buttons:** Add `Collapse` button and update thin-type overlay button icons ([ac90242](https://github.com/anddea/revanced-patches/commit/ac902425787b1d5786f4b6034ca1185e4074d0ba))
* **YouTube - Shorts components:** Add `Hide Use this sound button` setting ([aec5326](https://github.com/anddea/revanced-patches/commit/aec5326712262a8a16545a0ef1621a7c77eaa243))
* **YouTube - Shorts components:** Add settings - `Hide floating button`, `Hide Trends button`, `Hide Use template button` ([b9f0bd8](https://github.com/anddea/revanced-patches/commit/b9f0bd8ee2b714f9b3219edcff2b7abc50efb7af))
* **YouTube - Shorts components:** Clarify the description of some settings ([53b690c](https://github.com/anddea/revanced-patches/commit/53b690ca1ea02106e273ccd616dd163f8a2189e6))
* **YouTube - Spoof client:** Allow forcing AVC codec with iOS ([beb94d1](https://github.com/anddea/revanced-patches/commit/beb94d1d5cecf039c2ede7cdf2c8199a5739b0b9))
* **YouTube Music - Video playback:** Add an option to disable toasts when changing the default values ([a663655](https://github.com/anddea/revanced-patches/commit/a66365558a0fb489842bdd73324df798c090549b))
* **YouTube Music:** Add support versions `7.15.52` ~ `7.16.52` ([26ff170](https://github.com/anddea/revanced-patches/commit/26ff170d3acb87a2348f2b3e646bc8afc9936185))
* **YouTube:** Add `Spoof streaming data` patch ([a792753](https://github.com/anddea/revanced-patches/commit/a792753b2bec84790ee4023c8572f712415097e2))
* **YouTube:** Remove `Spoof client` patch ([4c7538e](https://github.com/anddea/revanced-patches/commit/4c7538e921d1c6afef7e4eeb19c2ac1bae9b86d5))

# [2.228.0-dev.12](https://github.com/anddea/revanced-patches/compare/v2.228.0-dev.11...v2.228.0-dev.12) (2024-08-16)


### Bug Fixes

* **YouTube - Video information:** App crash when casting ([ea08ad8](https://github.com/anddea/revanced-patches/commit/ea08ad8845a6b32b1a47995ed607e952c30630a5))
* **YouTube Music - Sanitize sharing links:** Tracking parameters are not removed from the system share panel ([5774c2d](https://github.com/anddea/revanced-patches/commit/5774c2d3d98781a6ba871f39383ee56f82eb3fbe))


### Features

* **YouTube:** Add `Change share sheet` patch ([af81ee7](https://github.com/anddea/revanced-patches/commit/af81ee72b1c4e5d2d86753d833e038ce99ae55de))

# [2.228.0-dev.11](https://github.com/anddea/revanced-patches/compare/v2.228.0-dev.10...v2.228.0-dev.11) (2024-08-08)


### Bug Fixes

* **YouTube - Translations:** Update Italian translation ([936c740](https://github.com/anddea/revanced-patches/commit/936c74067d896cc779fc15eec61116eb20862f09))

# [2.228.0-dev.10](https://github.com/anddea/revanced-patches/compare/v2.228.0-dev.9...v2.228.0-dev.10) (2024-08-08)


### Bug Fixes

* **YouTube - Translations:** Fix `Italian` translations ([#796](https://github.com/anddea/revanced-patches/issues/796)) ([66f0d1b](https://github.com/anddea/revanced-patches/commit/66f0d1bfd839c0f597e577856bc9e2537ae2e9a3))

# [2.228.0-dev.9](https://github.com/anddea/revanced-patches/compare/v2.228.0-dev.8...v2.228.0-dev.9) (2024-08-07)


### Bug Fixes

* **YouTube - Overlay buttons:** Removed unused `Experimental flags` section ([d96ee79](https://github.com/anddea/revanced-patches/commit/d96ee7945b5f97b3e3d4fe94ff5a32f0ec75c8c7))

# [2.228.0-dev.8](https://github.com/anddea/revanced-patches/compare/v2.228.0-dev.7...v2.228.0-dev.8) (2024-08-07)


### Bug Fixes

* **YouTube - Hook download actions:** `Override playlist download button` setting does not work in `Download playlist` menu of flyout panel ([2c4d8c3](https://github.com/anddea/revanced-patches/commit/2c4d8c315cae4339331398f708362c4c4e8343fa))
* **YouTube - Hook download actions:** Video download button was not responding ([fa53ea5](https://github.com/anddea/revanced-patches/commit/fa53ea58b6011eb0627d48f6f8bc85d9092b26f3))
* **YouTube - Overlay buttons:** `Always repeat` button doesn't work when the video is minimized ([e03741f](https://github.com/anddea/revanced-patches/commit/e03741f0ac8073186f993a76495ccc86bde1a092))
* **YouTube:** `Overlay buttons` patch fails ([09c8cc5](https://github.com/anddea/revanced-patches/commit/09c8cc5e3d2f315ce1d5182341ea7ff34633495d))

# [2.228.0-dev.7](https://github.com/anddea/revanced-patches/compare/v2.228.0-dev.6...v2.228.0-dev.7) (2024-08-07)


### Bug Fixes

* **YouTube - SponsorBlock:** Improve create segment manual seek accuracy ([f0cefa8](https://github.com/anddea/revanced-patches/commit/f0cefa85a4288bda0e3f7324629f1c2a0bcc7839))
* **YouTube - Spoof client:** Change default values ([b60c09a](https://github.com/anddea/revanced-patches/commit/b60c09afb2f7d6faa899cc0dee8e063989d25a90))
* **YouTube - Spoof client:** Fix background playback issue with livestream on iOS clients ([0ef9a65](https://github.com/anddea/revanced-patches/commit/0ef9a655ce4a5f4ba5cd72ff3138b7e7d03b2613))
* **YouTube - Spoof client:** Partial fix for watch history issue of brand accounts on iOS clients ([2294ffb](https://github.com/anddea/revanced-patches/commit/2294ffb1640661e4421887eef8b3bd6ddff49fc1))


### Features

* Merge RVX v4.12.1-dev.1 ([#791](https://github.com/anddea/revanced-patches/issues/791)) ([de1ddcf](https://github.com/anddea/revanced-patches/commit/de1ddcfe050660c044f68e2610590d94eff45b10))
* **YouTube - Hook download actions:** Add package field in `Hook download actions` patch ([d32838a](https://github.com/anddea/revanced-patches/commit/d32838acf3f36bd01e5745516c993d9c69014b87))
* **YouTube - Shorts components:** Move `Change Shorts repeat state` setting to `Experimental Flags` ([112060a](https://github.com/anddea/revanced-patches/commit/112060a75316b293671f1cec07730d7a05ad3a33))
* **YouTube Music:** Add `Change share sheet` patch ([f4ebfff](https://github.com/anddea/revanced-patches/commit/f4ebfffa3dbd7fe5947b4d7e77ee80bbaf70a627))
* **YouTube Music:** Add support version `7.12.52` ~ `7.13.52` ([4670f1d](https://github.com/anddea/revanced-patches/commit/4670f1d040dcf71376b5870b4330052800fadbd7))

# [2.228.0-dev.6](https://github.com/anddea/revanced-patches/compare/v2.228.0-dev.5...v2.228.0-dev.6) (2024-08-04)


### Features

* **YouTube - Default Quality & Speed:** Add an option to disable toasts when changing the default values ([cc95f31](https://github.com/anddea/revanced-patches/commit/cc95f316485fe1759621b37471980c0ffe14d7cd))

# [2.228.0-dev.5](https://github.com/anddea/revanced-patches/compare/v2.228.0-dev.4...v2.228.0-dev.5) (2024-08-04)


### Bug Fixes

* **YouTube - Custom branding:** Fix patch error regarding `Xisr Yellow` ([dae0a79](https://github.com/anddea/revanced-patches/commit/dae0a793acd2c50e8bda2c8809d3e377101d8c41))

# [2.228.0-dev.4](https://github.com/anddea/revanced-patches/compare/v2.228.0-dev.3...v2.228.0-dev.4) (2024-08-04)


### Bug Fixes

* **YouTube - Custom Branding:** Fixed broken splash animation for `Xisr Yellow` ([#758](https://github.com/anddea/revanced-patches/issues/758)) ([b5ea4b1](https://github.com/anddea/revanced-patches/commit/b5ea4b1f41a43d8ab473bea0212d7f42564dd5b5))


### Features

* **YouTube - Download Playlist Button:** Add playlist download button ([#761](https://github.com/anddea/revanced-patches/issues/761)) ([449d45a](https://github.com/anddea/revanced-patches/commit/449d45aaff4be67937a89c177f3e6ee8b8e5d489))

# [2.228.0-dev.3](https://github.com/anddea/revanced-patches/compare/v2.228.0-dev.2...v2.228.0-dev.3) (2024-07-31)


### Bug Fixes

* **YouTube - Hide feed components:** Sometimes `Hide carousel shelf` setting doesn't work ([f53ce46](https://github.com/anddea/revanced-patches/commit/f53ce46c1461ac8699af767f03f92a20e7c1ed65))


### Features

* **YouTube Music - Player components:** Add settings `Disable miniplayer gesture`, `Disable player gesture` ([0bf84f9](https://github.com/anddea/revanced-patches/commit/0bf84f9d4cf3cad63b4cb6adbac1334be966e5ed))
* **YouTube Music:** Add support version `7.11.51` ~ `7.12.51` ([b8a62ae](https://github.com/anddea/revanced-patches/commit/b8a62aeb0528f5ef513330ae5ef1790ffe4cd920))

# [2.228.0-dev.2](https://github.com/anddea/revanced-patches/compare/v2.228.0-dev.1...v2.228.0-dev.2) (2024-07-29)


### Bug Fixes

* **YouTube - Client spoof:** Some side effects of iOS client ([823711e](https://github.com/anddea/revanced-patches/commit/823711e84bc95b88faa620690ee0fb0960b93808))
* **YouTube - Disable auto captions:** Turning on `Disable forced auto captions` will disable subtitles ([f4dc6d3](https://github.com/anddea/revanced-patches/commit/f4dc6d39b75a61ae954cc7657551535499826f5f))
* **YouTube - Toolbar components:** Turning on the `Hide voice search button` setting makes the margin of the searchbar 0 ([ca02dba](https://github.com/anddea/revanced-patches/commit/ca02dba30710decc4ddea07318e72a9966124665))


### Features

* **YouTube - Description components:** Add `Hide Contents section` setting ([e8358ff](https://github.com/anddea/revanced-patches/commit/e8358ffc680693e2923e3c03933b9fcfb0874eb7))
* **YouTube - Overlay buttons:** Add patch option `Change top buttons` ([504a1fe](https://github.com/anddea/revanced-patches/commit/504a1fe46ae97b7b328c4245941c69be698bb4f3))
* **YouTube - Player components:** Add `Hide zoom overlay` setting ([00640e6](https://github.com/anddea/revanced-patches/commit/00640e661753802439dfba65827307e7e703fb14))
* **YouTube & Music - Custom branding icon:** Rename `Revancify Yellow` To `Xisr Yellow` ([#756](https://github.com/anddea/revanced-patches/issues/756)) ([26d7deb](https://github.com/anddea/revanced-patches/commit/26d7debb8d40013b65b66ac1d56f13c01755ea23))
* **YouTube & Music - Custom branding icon:** Update `Xisr Yellow` icon ([#755](https://github.com/anddea/revanced-patches/issues/755)) ([c1dfd1f](https://github.com/anddea/revanced-patches/commit/c1dfd1f20b777828f57c69bebb9d1f85190f8c7c))
* **YouTube Music - Hide layout components:** Add `Hide settings menu` setting ([78b61dc](https://github.com/anddea/revanced-patches/commit/78b61dc799c4a3106a6800b176f464b8465b27d7))
* **YouTube Music:** Add support version `7.10.52` ([a842d17](https://github.com/anddea/revanced-patches/commit/a842d1743d13dac33db8ba0179f18289b4a8a742))
* **YouTube:** Add `Watch history` patch ([f1fd6e6](https://github.com/anddea/revanced-patches/commit/f1fd6e68f19d9c6ba45efc081e7ac50d42ef8529))

# [2.228.0-dev.1](https://github.com/anddea/revanced-patches/compare/v2.227.1-dev.1...v2.228.0-dev.1) (2024-07-26)


### Features

* **Custom Branding Icons:** Change default icon to `Revancify Yellow` ([#752](https://github.com/anddea/revanced-patches/issues/752)) ([60163db](https://github.com/anddea/revanced-patches/commit/60163dbde9d90035763ed66827515485393e6b4d))

## [2.227.1-dev.1](https://github.com/anddea/revanced-patches/compare/v2.227.0...v2.227.1-dev.1) (2024-07-26)


### Bug Fixes

* **YouTube - Custom branding icon:** Patch failed for some icons ([97bc461](https://github.com/anddea/revanced-patches/commit/97bc461be57e5ed4f37dd56b3df19cfb933b4d39))

# [2.227.0](https://github.com/anddea/revanced-patches/compare/v2.226.0...v2.227.0) (2024-07-25)


### Bug Fixes

* **Change version code:** Change to a universal patch ([11a00ca](https://github.com/anddea/revanced-patches/commit/11a00ca5c046806124b6441904ce66df3ce002a6))
* Patch error due to invalid strings ([5069303](https://github.com/anddea/revanced-patches/commit/5069303f9dcc08a56a3d8582832db8f869e7245b))
* **Reddit - Change version code:** `Version code` option is not available in RVX Manager ([9a4788d](https://github.com/anddea/revanced-patches/commit/9a4788d1c0dc089088990e8d561cd8c976b4ed55))
* **Shorts components:** `Hide sound button` doesn't work (A/B tests) ([234feb7](https://github.com/anddea/revanced-patches/commit/234feb786b9b391815a2555c0a49aff66b66e5cf))
* Update broken Translations ([f2c2b21](https://github.com/anddea/revanced-patches/commit/f2c2b21821a497c8a88de9085f47b9c20c93a2e9))
* **YouTube - Custom branding icon:** MMT splash icon were missing ([6f29eec](https://github.com/anddea/revanced-patches/commit/6f29eecd0a98016e65492df8a47942ab1f0e2cb9))
* **YouTube - Custom Branding:** Patch fails when selecting some custom icons ([3660723](https://github.com/anddea/revanced-patches/commit/36607234cb8755d9e703d342674284dc2dbd4c8c))
* **YouTube - Custom header for YouTube:** Custom headers do not change (A/B tests) ([7b3e52d](https://github.com/anddea/revanced-patches/commit/7b3e52d4fefa5f67add79b47cbca84b62108070c))
* **YouTube - Disable forced auto captions:** Subtitles don't work after playing Shorts ([b1d091f](https://github.com/anddea/revanced-patches/commit/b1d091f96107936cd48b56cf20cb257c2e9de61e))
* **YouTube - Overlay buttons:** `Mute Volume` button was black when light theme is enabled ([ad99667](https://github.com/anddea/revanced-patches/commit/ad99667ab1b5dc6fa8256978c024f05bbbcc552c))
* **YouTube - Overlay buttons:** Image of the `Mute video` button is reversed ([9b5ebab](https://github.com/anddea/revanced-patches/commit/9b5ebab8e857fb163e26019353a3001f7eb3457f))
* **YouTube - Settings:** Some settings were duplicated ([4e7d994](https://github.com/anddea/revanced-patches/commit/4e7d994ff8805aa602326357135669a2a9e37375))
* **YouTube - Settings:** Toolbar added twice to RVX settings ([6346a5e](https://github.com/anddea/revanced-patches/commit/6346a5e7687cf37f7ce175a30c32c2c9df584f3a))
* **YouTube - SponsorBlock:** Skip segments when casting ([a40bbcb](https://github.com/anddea/revanced-patches/commit/a40bbcb85447673c52eef94874148ebcf3bb6c16))
* **YouTube - Theme:** Reverts background color of `More comments` icon in live chats ([3c7f976](https://github.com/anddea/revanced-patches/commit/3c7f9764c18eed33b6577e20f86c45df94a82091))
* **YouTube - Translations:** Language `de-rDE` was giving warnings during compilation ([20617d5](https://github.com/anddea/revanced-patches/commit/20617d51937c6117de0bd4735bf65e6cd4fa5ef4))
* **YouTube - Video playback:** Default video quality does not apply ([04fa20d](https://github.com/anddea/revanced-patches/commit/04fa20da4dfff3772904be3e8be634a1f3c492e0))
* **YouTube - Visual preferences icons:** Add missing `Custom branding icons` ([27efd27](https://github.com/anddea/revanced-patches/commit/27efd27bc0296ba43445a0ece90dbf81bf69706d))
* **YouTube - VIsual preferences icons:** Revert ([c002788](https://github.com/anddea/revanced-patches/commit/c00278891f01b2a197674c79a9bf27341edfd47b))
* **YouTube Music - Visual preferences icons:** Add missing `Custom branding icons` ([52d581c](https://github.com/anddea/revanced-patches/commit/52d581cc48567b46fa496375b7e079774bd7942c))
* **YouTube:** Bring back missing strings ([d47016a](https://github.com/anddea/revanced-patches/commit/d47016aa954d9dc9c308f7207818dbf29a8a5d80))


### Features

* Merge RVX v4.10.1 ([#691](https://github.com/anddea/revanced-patches/issues/691)) ([a305ca9](https://github.com/anddea/revanced-patches/commit/a305ca95c32ba69a513c9ce9bf681d3a414f16f9))
* Merge RVX v4.10.2-dev.1 ([eb5f944](https://github.com/anddea/revanced-patches/commit/eb5f9449daf1dcbe8ce1c51b39e3371e7f2146b2))
* Merge the `Custom package name` patch into the `GmsCore support` patch and add patch options `GmsCoreVendorGroupId`, `CheckGmsCore`, `PackageNameYouTube`, `PackageNameYouTubeMusic` ([2b4931a](https://github.com/anddea/revanced-patches/commit/2b4931a2151984c57b0f9d3f660ccadd502609ca))
* **YouTube - Alternative thumbnails:** Add alternative domain ([5a86268](https://github.com/anddea/revanced-patches/commit/5a86268e7d5ae785f8cf6b81d4a1c120dfd0c542))
* **YouTube - Bypass image region restrictions:** Bring back setting to change alternative domain ([a037281](https://github.com/anddea/revanced-patches/commit/a037281dd1da76fd55ee5e3f537e99c8ffe1199f))
* **YouTube - Custom branding icon:** Add old splash animation for `Revancify Red` and `Revancify Blue` ([ed2da7e](https://github.com/anddea/revanced-patches/commit/ed2da7e36a64a4b2aa653281ed7e762f7a0dd7b7))
* **YouTube - Custom branding icon:** Custom header support for `Revancify Yellow` ([#656](https://github.com/anddea/revanced-patches/issues/656)) ([72dfa7e](https://github.com/anddea/revanced-patches/commit/72dfa7e2d00e65d027eb0ff423764f79d04f1018))
* **YouTube - Custom branding icon:** Update old splash animation for `Revancify Red` and `Revancify Blue` ([ff70195](https://github.com/anddea/revanced-patches/commit/ff7019555f536e530d5406469d22ac21dced11dd))
* **YouTube - Custom Shorts action buttons:** Add `YouTube` (unchanged) to selectable patch options ([0b77187](https://github.com/anddea/revanced-patches/commit/0b77187699f5c045f8f316dc5cad0c09ccf1917a))
* **YouTube - Force player buttons background:** Add an option to change the color and opacity of the player buttons' background ([eab9795](https://github.com/anddea/revanced-patches/commit/eab979534b5b98fb532a3c6ad79d338e8f23ab4c))
* **YouTube - Hide feed components:** Add `Match full word` option for keyword filtering ([cd12a83](https://github.com/anddea/revanced-patches/commit/cd12a838b1e1f87c18af0f06fd0b1cd09974a8fb))
* **YouTube - Miniplayer:** Add `Enable double-tap action` setting ([157f25a](https://github.com/anddea/revanced-patches/commit/157f25a94a7d5aa0be46d9c39efd8b088a713806))
* **YouTube - Overlay buttons:** Add `Mute Video` button ([#684](https://github.com/anddea/revanced-patches/issues/684)) ([fb26c7a](https://github.com/anddea/revanced-patches/commit/fb26c7a1d9044780158db771cc05dc50115bb3a8))
* **YouTube - Player components:** `Hide player popup panels` setting now hides the products panel ([e96317b](https://github.com/anddea/revanced-patches/commit/e96317b703bc645b657ae697ed2790645bd54d7c))
* **YouTube - Searchbar:** Change cursor color dynamically ([#675](https://github.com/anddea/revanced-patches/issues/675)) ([e5babda](https://github.com/anddea/revanced-patches/commit/e5babda4e8f1fd054ad08bee948f22c8a735cb84))
* **YouTube - Settings:** Change cursor color dynamically in searchbar ([5133265](https://github.com/anddea/revanced-patches/commit/51332654c1e8419ccaa802f90e5bdb9e40fe9f96))
* **YouTube - Settings:** Improved sorting of settings ([fc8bb8c](https://github.com/anddea/revanced-patches/commit/fc8bb8c350955ffed7d1850b8b94719577a24891))
* **YouTube - Settings:** Make `InsertPosition` case-insensitive and interchangeable between Setting name and Setting key ([#713](https://github.com/anddea/revanced-patches/issues/713)) ([269dc50](https://github.com/anddea/revanced-patches/commit/269dc50f707e6e15ff95a956dad34b4151860649))
* **YouTube - Settings:** Show AlertDialog when changing some settings value (matches ReVanced) ([3f301e0](https://github.com/anddea/revanced-patches/commit/3f301e0c4226d77098424b74b44dcb5ebf0ba189))
* **YouTube - Shorts components:** Add `Double-tap animation` settings ([a1868ec](https://github.com/anddea/revanced-patches/commit/a1868ecae8f74ca9d14a616707a5c94058d79591))
* **YouTube - Shorts components:** Add `Enable timestamps`, `Timestamp long press action`, `Meta panel bottom margin` settings ([ad087ff](https://github.com/anddea/revanced-patches/commit/ad087ff2bc184b2cf9eb76e02c4dad719f2c6896))
* **YouTube - Shorts components:** Add `Hide paused header` setting ([b044b61](https://github.com/anddea/revanced-patches/commit/b044b61242c7e4200373debc57975482b81c070b))
* **YouTube - Shorts:** Add Original Outline Icons ([#663](https://github.com/anddea/revanced-patches/issues/663)) ([35a65f5](https://github.com/anddea/revanced-patches/commit/35a65f5e873bebc8ddf151cb194fe0d43f53022b))
* **YouTube - Shorts:** Rename ShortsOverlayButtonsPatch to ShortsActionButtonsPatch ([c3cf914](https://github.com/anddea/revanced-patches/commit/c3cf914c1b6c55d0e005d82077e639d59fb627d1))
* **YouTube - Sponsorblock:** Add content descriptions to `New Segment` buttons ([1deec38](https://github.com/anddea/revanced-patches/commit/1deec386beded1e2d685c3306a61ec8601691cb1))
* **YouTube - Swipe controls:** Add `Enable save and restore brightness` setting (Match to ReVanced) ([4fb9334](https://github.com/anddea/revanced-patches/commit/4fb9334c1597fea75aecd7873ee57d4a5360473a))
* **YouTube - Toolbar components:** Add `Hide image search button` settings ([457df98](https://github.com/anddea/revanced-patches/commit/457df9848340eec17c15f0fa6b156afe63c0975e))
* **YouTube - Translations:** Update `Chinese Traditional` ([#666](https://github.com/anddea/revanced-patches/issues/666)) ([4f383eb](https://github.com/anddea/revanced-patches/commit/4f383eb45aa0610b1b27f039a718288ee193564a))
* **YouTube - Visual preferences icons:** RVX settings icon now changes even when the `Custom branding icon for YouTube` patch option is set to `YouTube` (unchanged) ([770b39b](https://github.com/anddea/revanced-patches/commit/770b39b6c08896041d7b227f6cb9cb8ddb2be1a5))
* **YouTube & YouTube Music - Custom branding icon:** Updated `Revancify Yellow` icon  ([#689](https://github.com/anddea/revanced-patches/issues/689)) ([b86e084](https://github.com/anddea/revanced-patches/commit/b86e084b47da31aea5349d424902f5be11d4da99))
* **YouTube Music - Custom branding icon:** Add `Revancify Yellow` header ([#670](https://github.com/anddea/revanced-patches/issues/670)) ([3dfcadb](https://github.com/anddea/revanced-patches/commit/3dfcadb2f1cdb7dafefe9f1337fc31f4d829a184))
* **YouTube Music - Custom branding icon:** Updated `AFN` icons ([#724](https://github.com/anddea/revanced-patches/issues/724)) ([700af02](https://github.com/anddea/revanced-patches/commit/700af022f47a70d9f611dc0e9555cfc2840992f6))
* **YouTube Music - Thumbnails:** Add `Alternative domain` patch ([e51c9a4](https://github.com/anddea/revanced-patches/commit/e51c9a4d766cd8928449743dd8c6b09e30d0b945))
* **YouTube Music:** Add support version `7.08.53` ([259682b](https://github.com/anddea/revanced-patches/commit/259682b7c0f59ecac0468ee0c7a067c85d5f6bdc))
* **YouTube Music:** Add support versions `7.06.54` ~ `7.07.51` ([dc1e29a](https://github.com/anddea/revanced-patches/commit/dc1e29a77d06b72e6e48a3732b7f9ee305c53244))
* **YouTube Music:** Add support versions `7.07.52` ~ `7.08.52` ([11a668b](https://github.com/anddea/revanced-patches/commit/11a668b52a3469dc64bc1a253711ca213272e4cf))
* **YouTube Music:** Add support versions `7.08.54` ~ `7.10.51` ([0098528](https://github.com/anddea/revanced-patches/commit/009852881590e4a83038af29ce0f34b230d848a2))
* **YouTube Music:** Integrate `Hide double tap overlay filter` patch into the `Player components` patch ([9bd92bb](https://github.com/anddea/revanced-patches/commit/9bd92bb25e610c347f6b3c6712ade0fb2b553271))
* **YouTube:** Add content descriptions to improve accessibility ([468978c](https://github.com/anddea/revanced-patches/commit/468978c77d0b25ab1b70e70f80b3cb2ec678b546))
* **YouTube:** Add support version `19.25.39`, drop support version `19.23.40` ([7a5d939](https://github.com/anddea/revanced-patches/commit/7a5d9394cd7ddf3a05363bdb43611504c5872e97))
* **YouTube:** DeArrow alternative domain ([#672](https://github.com/anddea/revanced-patches/issues/672)) ([ac46f0a](https://github.com/anddea/revanced-patches/commit/ac46f0af2f317629bb4e08bbcba16bb53516a975))
* **YouTube:** Drop support versions `19.17.41` ~ `19.25.39` ([e6b589b](https://github.com/anddea/revanced-patches/commit/e6b589b68ae7774b5104743670c4eb8be1d140cc))
* **YouTube:** Integrate `Change Shorts repeat state` patch into the `Shorts components` patch ([ccc69ec](https://github.com/anddea/revanced-patches/commit/ccc69ec8b501f3877db9f658f637dd272dccafb2))
* **YouTube:** Integrate `Hide double tap overlay filter` patch into the `Player components` patch ([d7ccd0d](https://github.com/anddea/revanced-patches/commit/d7ccd0dd352339d44f3e6330d6396876150b53c2))
* **YouTube:** Separate the `Bypass image region restrictions` patch from the `Alternative thumbnails` patch (Reflecting changes in ReVanced) ([5d41bff](https://github.com/anddea/revanced-patches/commit/5d41bffbeb93e22cc348ebd9f928b67ea506c92c))

# [2.227.0-dev.24](https://github.com/anddea/revanced-patches/compare/v2.227.0-dev.23...v2.227.0-dev.24) (2024-07-22)


### Features

* **YouTube - Bypass image region restrictions:** Bring back setting to change alternative domain ([a037281](https://github.com/anddea/revanced-patches/commit/a037281dd1da76fd55ee5e3f537e99c8ffe1199f))
* **YouTube - Force player buttons background:** Add an option to change the color and opacity of the player buttons' background ([eab9795](https://github.com/anddea/revanced-patches/commit/eab979534b5b98fb532a3c6ad79d338e8f23ab4c))

# [2.227.0-dev.23](https://github.com/anddea/revanced-patches/compare/v2.227.0-dev.22...v2.227.0-dev.23) (2024-07-18)


### Bug Fixes

* **Change version code:** Change to a universal patch ([11a00ca](https://github.com/anddea/revanced-patches/commit/11a00ca5c046806124b6441904ce66df3ce002a6))


### Features

* Merge the `Custom package name` patch into the `GmsCore support` patch and add patch options `GmsCoreVendorGroupId`, `CheckGmsCore`, `PackageNameYouTube`, `PackageNameYouTubeMusic` ([2b4931a](https://github.com/anddea/revanced-patches/commit/2b4931a2151984c57b0f9d3f660ccadd502609ca))
* **YouTube - Player components:** `Hide player popup panels` setting now hides the products panel ([e96317b](https://github.com/anddea/revanced-patches/commit/e96317b703bc645b657ae697ed2790645bd54d7c))
* **YouTube - Swipe controls:** Add `Enable save and restore brightness` setting (Match to ReVanced) ([4fb9334](https://github.com/anddea/revanced-patches/commit/4fb9334c1597fea75aecd7873ee57d4a5360473a))
* **YouTube Music:** Add support versions `7.08.54` ~ `7.10.51` ([0098528](https://github.com/anddea/revanced-patches/commit/009852881590e4a83038af29ce0f34b230d848a2))
* **YouTube:** Separate the `Bypass image region restrictions` patch from the `Alternative thumbnails` patch (Reflecting changes in ReVanced) ([5d41bff](https://github.com/anddea/revanced-patches/commit/5d41bffbeb93e22cc348ebd9f928b67ea506c92c))

# [2.227.0-dev.22](https://github.com/anddea/revanced-patches/compare/v2.227.0-dev.21...v2.227.0-dev.22) (2024-07-15)


### Bug Fixes

* **YouTube - VIsual preferences icons:** Revert ([c002788](https://github.com/anddea/revanced-patches/commit/c00278891f01b2a197674c79a9bf27341edfd47b))

# [2.227.0-dev.21](https://github.com/anddea/revanced-patches/compare/v2.227.0-dev.20...v2.227.0-dev.21) (2024-07-15)


### Features

* **YouTube - Sponsorblock:** Add content descriptions to `New Segment` buttons ([1deec38](https://github.com/anddea/revanced-patches/commit/1deec386beded1e2d685c3306a61ec8601691cb1))
* **YouTube & YouTube Music - Custom branding icon:** Updated `Revancify Yellow` icon  ([#689](https://github.com/anddea/revanced-patches/issues/689)) ([b86e084](https://github.com/anddea/revanced-patches/commit/b86e084b47da31aea5349d424902f5be11d4da99))
* **YouTube Music - Custom branding icon:** Updated `AFN` icons ([#724](https://github.com/anddea/revanced-patches/issues/724)) ([700af02](https://github.com/anddea/revanced-patches/commit/700af022f47a70d9f611dc0e9555cfc2840992f6))

# [2.227.0-dev.20](https://github.com/anddea/revanced-patches/compare/v2.227.0-dev.19...v2.227.0-dev.20) (2024-07-14)


### Bug Fixes

* **YouTube - Disable forced auto captions:** Subtitles don't work after playing Shorts ([b1d091f](https://github.com/anddea/revanced-patches/commit/b1d091f96107936cd48b56cf20cb257c2e9de61e))
* **YouTube - Overlay buttons:** Image of the `Mute video` button is reversed ([9b5ebab](https://github.com/anddea/revanced-patches/commit/9b5ebab8e857fb163e26019353a3001f7eb3457f))
* **YouTube - SponsorBlock:** Skip segments when casting ([a40bbcb](https://github.com/anddea/revanced-patches/commit/a40bbcb85447673c52eef94874148ebcf3bb6c16))
* **YouTube - Video playback:** Default video quality does not apply ([04fa20d](https://github.com/anddea/revanced-patches/commit/04fa20da4dfff3772904be3e8be634a1f3c492e0))


### Features

* Merge RVX v4.10.2-dev.1 ([eb5f944](https://github.com/anddea/revanced-patches/commit/eb5f9449daf1dcbe8ce1c51b39e3371e7f2146b2))
* **YouTube - Custom branding icon:** Update old splash animation for `Revancify Red` and `Revancify Blue` ([ff70195](https://github.com/anddea/revanced-patches/commit/ff7019555f536e530d5406469d22ac21dced11dd))
* **YouTube - Shorts components:** Add `Hide paused header` setting ([b044b61](https://github.com/anddea/revanced-patches/commit/b044b61242c7e4200373debc57975482b81c070b))
* **YouTube Music - Thumbnails:** Add `Alternative domain` patch ([e51c9a4](https://github.com/anddea/revanced-patches/commit/e51c9a4d766cd8928449743dd8c6b09e30d0b945))
* **YouTube Music:** Add support version `7.08.53` ([259682b](https://github.com/anddea/revanced-patches/commit/259682b7c0f59ecac0468ee0c7a067c85d5f6bdc))
* **YouTube:** Drop support versions `19.17.41` ~ `19.25.39` ([e6b589b](https://github.com/anddea/revanced-patches/commit/e6b589b68ae7774b5104743670c4eb8be1d140cc))

# [2.227.0-dev.19](https://github.com/anddea/revanced-patches/compare/v2.227.0-dev.18...v2.227.0-dev.19) (2024-07-11)


### Bug Fixes

* **YouTube:** Bring back missing strings ([d47016a](https://github.com/anddea/revanced-patches/commit/d47016aa954d9dc9c308f7207818dbf29a8a5d80))

# [2.227.0-dev.19](https://github.com/anddea/revanced-patches/compare/v2.227.0-dev.18...v2.227.0-dev.19) (2024-07-11)


### Bug Fixes

* **YouTube:** Bring back missing strings ([d47016a](https://github.com/anddea/revanced-patches/commit/d47016aa954d9dc9c308f7207818dbf29a8a5d80))

# [2.227.0-dev.18](https://github.com/anddea/revanced-patches/compare/v2.227.0-dev.17...v2.227.0-dev.18) (2024-07-10)


### Bug Fixes

* **YouTube - Custom Branding:** Patch fails when selecting some custom icons ([3660723](https://github.com/anddea/revanced-patches/commit/36607234cb8755d9e703d342674284dc2dbd4c8c))

# [2.227.0-dev.17](https://github.com/anddea/revanced-patches/compare/v2.227.0-dev.16...v2.227.0-dev.17) (2024-07-09)


### Features

* **YouTube - Settings:** Make `InsertPosition` case-insensitive and interchangeable between Setting name and Setting key ([#713](https://github.com/anddea/revanced-patches/issues/713)) ([269dc50](https://github.com/anddea/revanced-patches/commit/269dc50f707e6e15ff95a956dad34b4151860649))

# [2.227.0-dev.16](https://github.com/anddea/revanced-patches/compare/v2.227.0-dev.15...v2.227.0-dev.16) (2024-07-07)


### Bug Fixes

* **YouTube - Translations:** Language `de-rDE` was giving warnings during compilation ([20617d5](https://github.com/anddea/revanced-patches/commit/20617d51937c6117de0bd4735bf65e6cd4fa5ef4))

# [2.227.0-dev.15](https://github.com/anddea/revanced-patches/compare/v2.227.0-dev.14...v2.227.0-dev.15) (2024-07-07)


### Bug Fixes

* Update broken Translations ([f2c2b21](https://github.com/anddea/revanced-patches/commit/f2c2b21821a497c8a88de9085f47b9c20c93a2e9))

# [2.227.0-dev.14](https://github.com/anddea/revanced-patches/compare/v2.227.0-dev.13...v2.227.0-dev.14) (2024-07-06)


### Bug Fixes

* Patch error due to invalid strings ([5069303](https://github.com/anddea/revanced-patches/commit/5069303f9dcc08a56a3d8582832db8f869e7245b))

# [2.227.0-dev.13](https://github.com/anddea/revanced-patches/compare/v2.227.0-dev.12...v2.227.0-dev.13) (2024-07-06)


### Bug Fixes

* **YouTube - Custom branding icon:** MMT splash icon were missing ([6f29eec](https://github.com/anddea/revanced-patches/commit/6f29eecd0a98016e65492df8a47942ab1f0e2cb9))

# [2.227.0-dev.12](https://github.com/anddea/revanced-patches/compare/v2.227.0-dev.11...v2.227.0-dev.12) (2024-07-06)


### Bug Fixes

* **YouTube - Settings:** Some settings were duplicated ([4e7d994](https://github.com/anddea/revanced-patches/commit/4e7d994ff8805aa602326357135669a2a9e37375))


### Features

* **YouTube - Settings:** Improved sorting of settings ([fc8bb8c](https://github.com/anddea/revanced-patches/commit/fc8bb8c350955ffed7d1850b8b94719577a24891))

# [2.227.0-dev.11](https://github.com/anddea/revanced-patches/compare/v2.227.0-dev.10...v2.227.0-dev.11) (2024-07-06)


### Features

* Merge RVX v4.10.1 ([#691](https://github.com/anddea/revanced-patches/issues/691)) ([a305ca9](https://github.com/anddea/revanced-patches/commit/a305ca95c32ba69a513c9ce9bf681d3a414f16f9))
* **YouTube - Alternative thumbnails:** Add alternative domain ([5a86268](https://github.com/anddea/revanced-patches/commit/5a86268e7d5ae785f8cf6b81d4a1c120dfd0c542))
* **YouTube - Custom branding icon:** Add old splash animation for `Revancify Red` and `Revancify Blue` ([ed2da7e](https://github.com/anddea/revanced-patches/commit/ed2da7e36a64a4b2aa653281ed7e762f7a0dd7b7))
* **YouTube - Miniplayer:** Add `Enable double-tap action` setting ([157f25a](https://github.com/anddea/revanced-patches/commit/157f25a94a7d5aa0be46d9c39efd8b088a713806))
* **YouTube - Settings:** Change cursor color dynamically in searchbar ([5133265](https://github.com/anddea/revanced-patches/commit/51332654c1e8419ccaa802f90e5bdb9e40fe9f96))
* **YouTube - Shorts components:** Add `Enable timestamps`, `Timestamp long press action`, `Meta panel bottom margin` settings ([ad087ff](https://github.com/anddea/revanced-patches/commit/ad087ff2bc184b2cf9eb76e02c4dad719f2c6896))
* **YouTube Music:** Add support versions `7.07.52` ~ `7.08.52` ([11a668b](https://github.com/anddea/revanced-patches/commit/11a668b52a3469dc64bc1a253711ca213272e4cf))
* **YouTube:** Add support version `19.25.39`, drop support version `19.23.40` ([7a5d939](https://github.com/anddea/revanced-patches/commit/7a5d9394cd7ddf3a05363bdb43611504c5872e97))
* **YouTube:** Integrate `Change Shorts repeat state` patch into the `Shorts components` patch ([ccc69ec](https://github.com/anddea/revanced-patches/commit/ccc69ec8b501f3877db9f658f637dd272dccafb2))

# [2.227.0-dev.10](https://github.com/anddea/revanced-patches/compare/v2.227.0-dev.9...v2.227.0-dev.10) (2024-07-05)


### Bug Fixes

* **YouTube - Overlay buttons:** `Mute Volume` button was black when light theme is enabled ([ad99667](https://github.com/anddea/revanced-patches/commit/ad99667ab1b5dc6fa8256978c024f05bbbcc552c))

# [2.227.0-dev.9](https://github.com/anddea/revanced-patches/compare/v2.227.0-dev.8...v2.227.0-dev.9) (2024-07-05)


### Features

* **YouTube - Overlay buttons:** Add `Mute Video` button ([#684](https://github.com/anddea/revanced-patches/issues/684)) ([fb26c7a](https://github.com/anddea/revanced-patches/commit/fb26c7a1d9044780158db771cc05dc50115bb3a8))

# [2.227.0-dev.8](https://github.com/anddea/revanced-patches/compare/v2.227.0-dev.7...v2.227.0-dev.8) (2024-07-04)


### Bug Fixes

* **YouTube Music - Visual preferences icons:** Add missing `Custom branding icons` ([52d581c](https://github.com/anddea/revanced-patches/commit/52d581cc48567b46fa496375b7e079774bd7942c))


### Features

* **YouTube:** Add content descriptions to improve accessibility ([468978c](https://github.com/anddea/revanced-patches/commit/468978c77d0b25ab1b70e70f80b3cb2ec678b546))

# [2.227.0-dev.7](https://github.com/anddea/revanced-patches/compare/v2.227.0-dev.6...v2.227.0-dev.7) (2024-07-03)


### Bug Fixes

* **YouTube - Visual preferences icons:** Add missing `Custom branding icons` ([27efd27](https://github.com/anddea/revanced-patches/commit/27efd27bc0296ba43445a0ece90dbf81bf69706d))


### Features

* **YouTube - Hide feed components:** Add `Match full word` option for keyword filtering ([cd12a83](https://github.com/anddea/revanced-patches/commit/cd12a838b1e1f87c18af0f06fd0b1cd09974a8fb))

# [2.227.0-dev.6](https://github.com/anddea/revanced-patches/compare/v2.227.0-dev.5...v2.227.0-dev.6) (2024-07-01)


### Reverts

* Revert "fix(YouTube - Shorts): Restore `TikTok` icons (#676)" ([ad814d4](https://github.com/anddea/revanced-patches/commit/ad814d4b4a8329c43642648e4dfb4827fa45e07f)), closes [#676](https://github.com/anddea/revanced-patches/issues/676)

# [2.227.0-dev.5](https://github.com/anddea/revanced-patches/compare/v2.227.0-dev.4...v2.227.0-dev.5) (2024-07-01)


### Bug Fixes

* **YouTube - Shorts:** Restore `TikTok` icons ([#676](https://github.com/anddea/revanced-patches/issues/676)) ([8f6c985](https://github.com/anddea/revanced-patches/commit/8f6c9850c632247ae5feec2815358912e53f9c2f))

# [2.227.0-dev.4](https://github.com/anddea/revanced-patches/compare/v2.227.0-dev.3...v2.227.0-dev.4) (2024-07-01)


### Features

* **YouTube - Searchbar:** Change cursor color dynamically ([#675](https://github.com/anddea/revanced-patches/issues/675)) ([e5babda](https://github.com/anddea/revanced-patches/commit/e5babda4e8f1fd054ad08bee948f22c8a735cb84))

# [2.227.0-dev.3](https://github.com/anddea/revanced-patches/compare/v2.227.0-dev.2...v2.227.0-dev.3) (2024-07-01)


### Bug Fixes

* **Reddit - Change version code:** `Version code` option is not available in RVX Manager ([9a4788d](https://github.com/anddea/revanced-patches/commit/9a4788d1c0dc089088990e8d561cd8c976b4ed55))
* **Shorts components:** `Hide sound button` doesn't work (A/B tests) ([234feb7](https://github.com/anddea/revanced-patches/commit/234feb786b9b391815a2555c0a49aff66b66e5cf))
* **YouTube - Custom header for YouTube:** Custom headers do not change (A/B tests) ([7b3e52d](https://github.com/anddea/revanced-patches/commit/7b3e52d4fefa5f67add79b47cbca84b62108070c))
* **YouTube - Settings:** Toolbar added twice to RVX settings ([6346a5e](https://github.com/anddea/revanced-patches/commit/6346a5e7687cf37f7ce175a30c32c2c9df584f3a))
* **YouTube - Theme:** Reverts background color of `More comments` icon in live chats ([3c7f976](https://github.com/anddea/revanced-patches/commit/3c7f9764c18eed33b6577e20f86c45df94a82091))


### Features

* **YouTube - Custom Shorts action buttons:** Add `YouTube` (unchanged) to selectable patch options ([0b77187](https://github.com/anddea/revanced-patches/commit/0b77187699f5c045f8f316dc5cad0c09ccf1917a))
* **YouTube - Settings:** Show AlertDialog when changing some settings value (matches ReVanced) ([3f301e0](https://github.com/anddea/revanced-patches/commit/3f301e0c4226d77098424b74b44dcb5ebf0ba189))
* **YouTube - Shorts components:** Add `Double-tap animation` settings ([a1868ec](https://github.com/anddea/revanced-patches/commit/a1868ecae8f74ca9d14a616707a5c94058d79591))
* **YouTube - Shorts:** Rename ShortsOverlayButtonsPatch to ShortsActionButtonsPatch ([c3cf914](https://github.com/anddea/revanced-patches/commit/c3cf914c1b6c55d0e005d82077e639d59fb627d1))
* **YouTube - Toolbar components:** Add `Hide image search button` settings ([457df98](https://github.com/anddea/revanced-patches/commit/457df9848340eec17c15f0fa6b156afe63c0975e))
* **YouTube - Visual preferences icons:** RVX settings icon now changes even when the `Custom branding icon for YouTube` patch option is set to `YouTube` (unchanged) ([770b39b](https://github.com/anddea/revanced-patches/commit/770b39b6c08896041d7b227f6cb9cb8ddb2be1a5))
* **YouTube Music - Custom branding icon:** Add `Revancify Yellow` header ([#670](https://github.com/anddea/revanced-patches/issues/670)) ([3dfcadb](https://github.com/anddea/revanced-patches/commit/3dfcadb2f1cdb7dafefe9f1337fc31f4d829a184))
* **YouTube Music:** Add support versions `7.06.54` ~ `7.07.51` ([dc1e29a](https://github.com/anddea/revanced-patches/commit/dc1e29a77d06b72e6e48a3732b7f9ee305c53244))
* **YouTube Music:** Integrate `Hide double tap overlay filter` patch into the `Player components` patch ([9bd92bb](https://github.com/anddea/revanced-patches/commit/9bd92bb25e610c347f6b3c6712ade0fb2b553271))
* **YouTube:** DeArrow alternative domain ([#672](https://github.com/anddea/revanced-patches/issues/672)) ([ac46f0a](https://github.com/anddea/revanced-patches/commit/ac46f0af2f317629bb4e08bbcba16bb53516a975))
* **YouTube:** Integrate `Hide double tap overlay filter` patch into the `Player components` patch ([d7ccd0d](https://github.com/anddea/revanced-patches/commit/d7ccd0dd352339d44f3e6330d6396876150b53c2))

# [2.227.0-dev.2](https://github.com/anddea/revanced-patches/compare/v2.227.0-dev.1...v2.227.0-dev.2) (2024-06-29)


### Features

* **YouTube - Shorts:** Add Original Outline Icons ([#663](https://github.com/anddea/revanced-patches/issues/663)) ([35a65f5](https://github.com/anddea/revanced-patches/commit/35a65f5e873bebc8ddf151cb194fe0d43f53022b))
* **YouTube - Translations:** Update `Chinese Traditional` ([#666](https://github.com/anddea/revanced-patches/issues/666)) ([4f383eb](https://github.com/anddea/revanced-patches/commit/4f383eb45aa0610b1b27f039a718288ee193564a))

# [2.227.0-dev.1](https://github.com/anddea/revanced-patches/compare/v2.226.0...v2.227.0-dev.1) (2024-06-26)


### Features

* **YouTube - Custom branding icon:** Custom header support for `Revancify Yellow` ([#656](https://github.com/anddea/revanced-patches/issues/656)) ([72dfa7e](https://github.com/anddea/revanced-patches/commit/72dfa7e2d00e65d027eb0ff423764f79d04f1018))

# [2.226.0](https://github.com/anddea/revanced-patches/compare/v2.225.0...v2.226.0) (2024-06-26)


### Bug Fixes

* **Custom branding icon:** Failed because of missing resources ([5e0723e](https://github.com/anddea/revanced-patches/commit/5e0723e52856a93f06f798b1fc18e18bbfa56490))
* **GmsCore support:** Spoof package name ([9c4e70c](https://github.com/anddea/revanced-patches/commit/9c4e70cf896e1ca9efc6c9b3766eca7c6869a413))
* **Hide ads:** app crashes in the old client ([2a61d08](https://github.com/anddea/revanced-patches/commit/2a61d08cb59d76115d0f0ddd7deecc8e02a245dc))
* **Reddit - Settings:** Patch option `RVX settings menu name` does not apply to header in ReVanced Extended settings ([4827a0f](https://github.com/anddea/revanced-patches/commit/4827a0fa0b1ee8f576fa1020f9a0378b79cdf9cc))
* **Settings:** Failed with custom RVXSettingsMenuName ([c0d3ed0](https://github.com/anddea/revanced-patches/commit/c0d3ed0b377f018913d217962088e935084c167c))
* **YouTube - Custom branding icon:** Add `Revancify Yellow` to patch options ([aea7060](https://github.com/anddea/revanced-patches/commit/aea70604ae326ec86ddec5b37d03a06673292545))
* **YouTube - Miniplayer:** `Hide expand and close buttons` setting is not disabled in `Modern 1` on YouTube 19.20.35+ ([b7c330a](https://github.com/anddea/revanced-patches/commit/b7c330ace90f9761cd06322eb0840b593d1e26d1))
* **YouTube - Settings:** `CairoSettings` is applied due to A/B testing ([bad0f92](https://github.com/anddea/revanced-patches/commit/bad0f929853890eaac7a21a4faaad5cf43077f74))
* **YouTube - Spoof client:** Player gestures not working when spoofing with `Android VR` client ([0cdc4f3](https://github.com/anddea/revanced-patches/commit/0cdc4f33c98cc16f5a302f2ca46a93434165bfd3))
* **YouTube - Spoof client:** Restore playback speed menu when spoofing to an iOS, Android TV, Android Testsuite client ([06ffb15](https://github.com/anddea/revanced-patches/commit/06ffb15d8bf5b91fa98910d975d3ad887e609789))
* **YouTube - Spoof client:** Seekbar thumbnail not shown in `Android Testsuite` client ([74d50b1](https://github.com/anddea/revanced-patches/commit/74d50b1b5ad5860a4f341039e953a7c38b457afb))
* **YouTube - Translations:** Removed some languages from UI ([93279da](https://github.com/anddea/revanced-patches/commit/93279da02684887dbb1f25668f64f49f2ca55391))
* **YouTube - Visual preferences icons:** Typo in QUIC ([409e283](https://github.com/anddea/revanced-patches/commit/409e2831b3c1ab9db1023e5f6257d4d4d327a592))
* **YouTube Music - Visual preferences icons:** Add missing custom branding icons ([1071471](https://github.com/anddea/revanced-patches/commit/10714717b69710f7c5eb364cb7d0a604c00dae55))
* **YouTube/Overlay buttons:** in devices that do not use `xxhdpi`, some buttons are not replaced correctly ([030b2f6](https://github.com/anddea/revanced-patches/commit/030b2f6fa43ce280266ce45a2f2272aa4d1c1eda))
* **YouTube:** `Hide animated button background` patch doesn't work ([37fac01](https://github.com/anddea/revanced-patches/commit/37fac01c5b173fbbdfa9c44043b086836cbb36cd))


### Features

* **Custom branding icon:** Add `Revancify Yellow` icon ([#533](https://github.com/anddea/revanced-patches/issues/533)) ([d3bdd97](https://github.com/anddea/revanced-patches/commit/d3bdd97c8afc205fca85627740d3da498afb2121))
* **GmsCore support:** Add `Don't show again` option for battery optimization dialog ([3069354](https://github.com/anddea/revanced-patches/commit/3069354e5e736dbbebc1a85cdde2762a436f1338))
* **Hide ads:** Add `Close fullscreen ads` settings ([a9fc181](https://github.com/anddea/revanced-patches/commit/a9fc181507e8e56f9d29e1ab97061fec1455100a))
* **Reddit/Settings for Reddit:** add patch option `RVX settings menu name` ([5d51d81](https://github.com/anddea/revanced-patches/commit/5d51d815a7d4948f17ee4133d818492cb406f61d))
* **Reddit:** Add `Change version code` patch ([ec7da6d](https://github.com/anddea/revanced-patches/commit/ec7da6d5c7f46cfc51a6b7121e712d1db3670b13))
* **Reddit:** Add `Hide recommended communities shelf` patch ([3a07f0a](https://github.com/anddea/revanced-patches/commit/3a07f0a379e500b03dcdb265136d79360fc313b6))
* **YouTube - Custom branding icon:** Add `MMT Blue`, `MMT Green`, `MMT Yellow` ([941216e](https://github.com/anddea/revanced-patches/commit/941216eff18351580ac665fe49300432729aba26))
* **YouTube - Custom branding icon:** Add new splash animations for all `Revancify` icons ([#629](https://github.com/anddea/revanced-patches/issues/629)) ([2d2e504](https://github.com/anddea/revanced-patches/commit/2d2e5045c94f409559e46f6871eabb64407d9443))
* **YouTube - Custom branding icon:** Add splash animation for `Revancify Blue`, `Revancify Red` and `Revancify Yellow` ([95fed8c](https://github.com/anddea/revanced-patches/commit/95fed8c986966f187e016d56d1c969db0ce9141b))
* **YouTube - Custom branding icon:** Add splash animations for AFN Blue and AFN Red ([f5c0178](https://github.com/anddea/revanced-patches/commit/f5c0178befc0d38998bd7f9d660d1147786bf549))
* **YouTube - Hide player flyout menu:** Add `Hide quality menu header` ([99af80b](https://github.com/anddea/revanced-patches/commit/99af80be0c5d84433cae983fa694e6ad48906e4a))
* **YouTube - Miniplayer:** Add `Enable drag and drop` setting (YouTube 19.23.40+) ([fa0ac0f](https://github.com/anddea/revanced-patches/commit/fa0ac0fc5dd710ed50f232c67820527e23cd9838))
* **YouTube - Navigation bar components:** Add `Enable translucent navigation bar` setting ([e9ff3c9](https://github.com/anddea/revanced-patches/commit/e9ff3c9aa61ea0d4090e02e1fe9722d96cee9841))
* **YouTube - Overlay buttons:** Add content descriptions to overlay buttons for improved accessibility ([4d61417](https://github.com/anddea/revanced-patches/commit/4d6141776c6255bf4fc31173dbedd4fe9cec188f))
* **YouTube - Searchbar:** Complete restyle ([#652](https://github.com/anddea/revanced-patches/issues/652)) ([8458e1a](https://github.com/anddea/revanced-patches/commit/8458e1ae561622d2a49a4dc3e71bb9157f2e153e))
* **YouTube - Seekbar components:** Add `Enable Cairo seekbar` setting (YouTube 19.23.40+) ([95ed714](https://github.com/anddea/revanced-patches/commit/95ed714c4ef0bf3c88ab534ebb00e7b6e83b41d4))
* **YouTube - Shorts components:** Add `Hide Super Thanks button` setting ([b0482c7](https://github.com/anddea/revanced-patches/commit/b0482c73271a8cae1c7da83153c935c061ab1431))
* **YouTube - Shorts overlay buttons:** Update `Outline` and `OutlineCircle` icons ([527681c](https://github.com/anddea/revanced-patches/commit/527681c2572231dd15660e765c7408efd5cef4f1))
* **YouTube - Spoof client:** Add `Show in Stats for nerds` setting ([b287a61](https://github.com/anddea/revanced-patches/commit/b287a61e480027689ea2ef792a84dcf1c9b002ab))
* **YouTube - Spoof client:** Selectively spoof client for general video / livestreams / Shorts / fallback (unplayable video) ([d92de62](https://github.com/anddea/revanced-patches/commit/d92de62fc05ba4df1343ddf270e78bd3f4e53e58))
* **YouTube - Start page:** Add `Playables` and `Courses / Learning` ([6c2c5b0](https://github.com/anddea/revanced-patches/commit/6c2c5b0060261dfaee47bf6c359b8db2ce9ce7ac))
* **YouTube - Translations:** Remove unselected languages from UI ([b8d3946](https://github.com/anddea/revanced-patches/commit/b8d3946094caca123a6661ac17b01c28792683f1))
* **YouTube - Translations:** Update `Ukrainian` ([#611](https://github.com/anddea/revanced-patches/issues/611)) ([dab2892](https://github.com/anddea/revanced-patches/commit/dab2892ca34dad17b5e21ce8a0516c9ac75897b9))
* **YouTube Music - Custom branding icon:** Add `MMT Blue`, `MMT Green` and `MMT Yellow` ([27b8aa7](https://github.com/anddea/revanced-patches/commit/27b8aa779642ef979ebd9448943cb8931dde647d))
* **YouTube Music/Settings for YouTube Music:** add patch option `RVX settings menu name` ([e62e2d3](https://github.com/anddea/revanced-patches/commit/e62e2d375175bf40aac8135b40b554aa69466c65))
* **YouTube Music:** Add `Enable Cairo splash animation` patch (YouTube Music 7.06.53+) ([a09dd4c](https://github.com/anddea/revanced-patches/commit/a09dd4c47e6bebb50dfa35b7da0b1b76d073d8bc))
* **YouTube Music:** Add `Visual preferences icons` ([8672b10](https://github.com/anddea/revanced-patches/commit/8672b1001a3ccd34102261738cdeb031f97cf572))
* **YouTube Music:** Add support version `7.04.51` ([62b19b8](https://github.com/anddea/revanced-patches/commit/62b19b8ca17aab73852ef261458a31b27fbf6748))
* **YouTube Music:** add support version `7.05.52` ([91f9dd8](https://github.com/anddea/revanced-patches/commit/91f9dd8db139c16ff573702d54cb7c40315b3c5f))
* **YouTube Music:** add support version `7.05.53` ([9c1c0c9](https://github.com/anddea/revanced-patches/commit/9c1c0c9a65de4738fe505ece707386dbf83885ef))
* **YouTube Music:** Add support versions `7.02.52` ~ `7.03.51` ([40df716](https://github.com/anddea/revanced-patches/commit/40df7164f7e465d03744b3a7e24fd8f9f1ac3584))
* **YouTube Music:** Add support versions `7.05.54` ~ `7.06.53` ([cc2bd1f](https://github.com/anddea/revanced-patches/commit/cc2bd1f060ee5c0282baaeedf64ba3473d50c4c2))
* **YouTube Music:** Remove `Replace Cast button` patch ([b65a118](https://github.com/anddea/revanced-patches/commit/b65a118ffab3af71822295b746b332602f2c5373))
* **YouTube/Hide action buttons:** add `Disable Like and Dislike button glow` setting ([34d8bb1](https://github.com/anddea/revanced-patches/commit/34d8bb1abe32d3e56cd220ba0cf52555a85fabfe))
* **YouTube:** Add `Enable OPUS codec` patch ([f4684df](https://github.com/anddea/revanced-patches/commit/f4684dfd3d46eb19844761ff7818fa691cdbc543))
* **YouTube:** add `Miniplayer` patch (Replaces `Enable tablet mini player` patch) ([0e873ba](https://github.com/anddea/revanced-patches/commit/0e873bac39b5aba5072001744c8e9920b45a4d23))
* **YouTube:** Add support version `19.20.35` ([45b5c5d](https://github.com/anddea/revanced-patches/commit/45b5c5dcb5cf7c6880ee4872a994373640e5b637))
* **YouTube:** add support version `19.21.40` ([5dfb419](https://github.com/anddea/revanced-patches/commit/5dfb4194030df04b163f017071489f6d22f31f46))
* **YouTube:** Add support version `19.23.40` ([19a14cd](https://github.com/anddea/revanced-patches/commit/19a14cd5d24c8867e1ee4c131f1e7a51763a1f11))
* **YouTube:** Remove `Spoof format stream data` patch ([35aeec3](https://github.com/anddea/revanced-patches/commit/35aeec3e12c8adb64dcfe1396980b9722cf4ccaa))

# [2.226.0-dev.20](https://github.com/anddea/revanced-patches/compare/v2.226.0-dev.19...v2.226.0-dev.20) (2024-06-26)


### Features

* **YouTube - Shorts overlay buttons:** Update `Outline` and `OutlineCircle` icons ([527681c](https://github.com/anddea/revanced-patches/commit/527681c2572231dd15660e765c7408efd5cef4f1))

# [2.226.0-dev.19](https://github.com/anddea/revanced-patches/compare/v2.226.0-dev.18...v2.226.0-dev.19) (2024-06-26)


### Features

* **YouTube - Searchbar:** Complete restyle ([#652](https://github.com/anddea/revanced-patches/issues/652)) ([8458e1a](https://github.com/anddea/revanced-patches/commit/8458e1ae561622d2a49a4dc3e71bb9157f2e153e))

# [2.226.0-dev.18](https://github.com/anddea/revanced-patches/compare/v2.226.0-dev.17...v2.226.0-dev.18) (2024-06-24)


### Bug Fixes

* **Settings:** Failed with custom RVXSettingsMenuName ([c0d3ed0](https://github.com/anddea/revanced-patches/commit/c0d3ed0b377f018913d217962088e935084c167c))
* **YouTube Music - Visual preferences icons:** Add missing custom branding icons ([1071471](https://github.com/anddea/revanced-patches/commit/10714717b69710f7c5eb364cb7d0a604c00dae55))

# [2.226.0-dev.17](https://github.com/anddea/revanced-patches/compare/v2.226.0-dev.16...v2.226.0-dev.17) (2024-06-23)


### Bug Fixes

* **GmsCore support:** Spoof package name ([9c4e70c](https://github.com/anddea/revanced-patches/commit/9c4e70cf896e1ca9efc6c9b3766eca7c6869a413))
* **Reddit - Settings:** Patch option `RVX settings menu name` does not apply to header in ReVanced Extended settings ([4827a0f](https://github.com/anddea/revanced-patches/commit/4827a0fa0b1ee8f576fa1020f9a0378b79cdf9cc))
* **YouTube - Miniplayer:** `Hide expand and close buttons` setting is not disabled in `Modern 1` on YouTube 19.20.35+ ([b7c330a](https://github.com/anddea/revanced-patches/commit/b7c330ace90f9761cd06322eb0840b593d1e26d1))
* **YouTube - Spoof client:** Seekbar thumbnail not shown in `Android Testsuite` client ([74d50b1](https://github.com/anddea/revanced-patches/commit/74d50b1b5ad5860a4f341039e953a7c38b457afb))
* **YouTube:** `Hide animated button background` patch doesn't work ([37fac01](https://github.com/anddea/revanced-patches/commit/37fac01c5b173fbbdfa9c44043b086836cbb36cd))


### Features

* **Reddit:** Add `Change version code` patch ([ec7da6d](https://github.com/anddea/revanced-patches/commit/ec7da6d5c7f46cfc51a6b7121e712d1db3670b13))
* **Reddit:** Add `Hide recommended communities shelf` patch ([3a07f0a](https://github.com/anddea/revanced-patches/commit/3a07f0a379e500b03dcdb265136d79360fc313b6))
* **YouTube - Miniplayer:** Add `Enable drag and drop` setting (YouTube 19.23.40+) ([fa0ac0f](https://github.com/anddea/revanced-patches/commit/fa0ac0fc5dd710ed50f232c67820527e23cd9838))
* **YouTube - Navigation bar components:** Add `Enable translucent navigation bar` setting ([e9ff3c9](https://github.com/anddea/revanced-patches/commit/e9ff3c9aa61ea0d4090e02e1fe9722d96cee9841))
* **YouTube - Seekbar components:** Add `Enable Cairo seekbar` setting (YouTube 19.23.40+) ([95ed714](https://github.com/anddea/revanced-patches/commit/95ed714c4ef0bf3c88ab534ebb00e7b6e83b41d4))
* **YouTube Music:** Add `Enable Cairo splash animation` patch (YouTube Music 7.06.53+) ([a09dd4c](https://github.com/anddea/revanced-patches/commit/a09dd4c47e6bebb50dfa35b7da0b1b76d073d8bc))
* **YouTube Music:** Add support versions `7.05.54` ~ `7.06.53` ([cc2bd1f](https://github.com/anddea/revanced-patches/commit/cc2bd1f060ee5c0282baaeedf64ba3473d50c4c2))
* **YouTube:** Add support version `19.23.40` ([19a14cd](https://github.com/anddea/revanced-patches/commit/19a14cd5d24c8867e1ee4c131f1e7a51763a1f11))

# [2.226.0-dev.16](https://github.com/anddea/revanced-patches/compare/v2.226.0-dev.15...v2.226.0-dev.16) (2024-06-21)


### Features

* **YouTube - Custom branding icon:** Add new splash animations for all `Revancify` icons ([#629](https://github.com/anddea/revanced-patches/issues/629)) ([2d2e504](https://github.com/anddea/revanced-patches/commit/2d2e5045c94f409559e46f6871eabb64407d9443))

# [2.226.0-dev.15](https://github.com/anddea/revanced-patches/compare/v2.226.0-dev.14...v2.226.0-dev.15) (2024-06-19)


### Features

* **YouTube Music - Custom branding icon:** Add `MMT Blue`, `MMT Green` and `MMT Yellow` ([27b8aa7](https://github.com/anddea/revanced-patches/commit/27b8aa779642ef979ebd9448943cb8931dde647d))

# [2.226.0-dev.14](https://github.com/anddea/revanced-patches/compare/v2.226.0-dev.13...v2.226.0-dev.14) (2024-06-18)


### Features

* **YouTube - Custom branding icon:** Add splash animation for `Revancify Blue`, `Revancify Red` and `Revancify Yellow` ([95fed8c](https://github.com/anddea/revanced-patches/commit/95fed8c986966f187e016d56d1c969db0ce9141b))

# [2.226.0-dev.13](https://github.com/anddea/revanced-patches/compare/v2.226.0-dev.12...v2.226.0-dev.13) (2024-06-17)


### Features

* **YouTube - Translations:** Update `Ukrainian` ([#611](https://github.com/anddea/revanced-patches/issues/611)) ([dab2892](https://github.com/anddea/revanced-patches/commit/dab2892ca34dad17b5e21ce8a0516c9ac75897b9))

# [2.226.0-dev.12](https://github.com/anddea/revanced-patches/compare/v2.226.0-dev.11...v2.226.0-dev.12) (2024-06-17)


### Features

* **YouTube - Custom branding icon:** Add `MMT Blue`, `MMT Green`, `MMT Yellow` ([941216e](https://github.com/anddea/revanced-patches/commit/941216eff18351580ac665fe49300432729aba26))
* **YouTube - Start page:** Add `Playables` and `Courses / Learning` ([6c2c5b0](https://github.com/anddea/revanced-patches/commit/6c2c5b0060261dfaee47bf6c359b8db2ce9ce7ac))

# [2.226.0-dev.11](https://github.com/anddea/revanced-patches/compare/v2.226.0-dev.10...v2.226.0-dev.11) (2024-06-14)


### Bug Fixes

* **YouTube - Translations:** Removed some languages from UI ([93279da](https://github.com/anddea/revanced-patches/commit/93279da02684887dbb1f25668f64f49f2ca55391))

# [2.226.0-dev.10](https://github.com/anddea/revanced-patches/compare/v2.226.0-dev.9...v2.226.0-dev.10) (2024-06-14)


### Features

* **YouTube - Custom branding icon:** Add splash animations for AFN Blue and AFN Red ([f5c0178](https://github.com/anddea/revanced-patches/commit/f5c0178befc0d38998bd7f9d660d1147786bf549))

# [2.226.0-dev.9](https://github.com/anddea/revanced-patches/compare/v2.226.0-dev.8...v2.226.0-dev.9) (2024-06-14)


### Bug Fixes

* **Hide ads:** app crashes in the old client ([2a61d08](https://github.com/anddea/revanced-patches/commit/2a61d08cb59d76115d0f0ddd7deecc8e02a245dc))
* **YouTube/Overlay buttons:** in devices that do not use `xxhdpi`, some buttons are not replaced correctly ([030b2f6](https://github.com/anddea/revanced-patches/commit/030b2f6fa43ce280266ce45a2f2272aa4d1c1eda))


### Features

* **Reddit/Settings for Reddit:** add patch option `RVX settings menu name` ([5d51d81](https://github.com/anddea/revanced-patches/commit/5d51d815a7d4948f17ee4133d818492cb406f61d))
* **YouTube Music/Settings for YouTube Music:** add patch option `RVX settings menu name` ([e62e2d3](https://github.com/anddea/revanced-patches/commit/e62e2d375175bf40aac8135b40b554aa69466c65))
* **YouTube Music:** add support version `7.05.52` ([91f9dd8](https://github.com/anddea/revanced-patches/commit/91f9dd8db139c16ff573702d54cb7c40315b3c5f))
* **YouTube Music:** add support version `7.05.53` ([9c1c0c9](https://github.com/anddea/revanced-patches/commit/9c1c0c9a65de4738fe505ece707386dbf83885ef))
* **YouTube/Hide action buttons:** add `Disable Like and Dislike button glow` setting ([34d8bb1](https://github.com/anddea/revanced-patches/commit/34d8bb1abe32d3e56cd220ba0cf52555a85fabfe))
* **YouTube:** add `Miniplayer` patch (Replaces `Enable tablet mini player` patch) ([0e873ba](https://github.com/anddea/revanced-patches/commit/0e873bac39b5aba5072001744c8e9920b45a4d23))
* **YouTube:** add support version `19.21.40` ([5dfb419](https://github.com/anddea/revanced-patches/commit/5dfb4194030df04b163f017071489f6d22f31f46))

# [2.226.0-dev.8](https://github.com/anddea/revanced-patches/compare/v2.226.0-dev.7...v2.226.0-dev.8) (2024-06-12)


### Features

* **YouTube - Translations:** Remove unselected languages from UI ([b8d3946](https://github.com/anddea/revanced-patches/commit/b8d3946094caca123a6661ac17b01c28792683f1))

# [2.226.0-dev.7](https://github.com/anddea/revanced-patches/compare/v2.226.0-dev.6...v2.226.0-dev.7) (2024-06-11)


### Bug Fixes

* **Custom branding icon:** Failed because of missing resources ([5e0723e](https://github.com/anddea/revanced-patches/commit/5e0723e52856a93f06f798b1fc18e18bbfa56490))

# [2.226.0-dev.6](https://github.com/anddea/revanced-patches/compare/v2.226.0-dev.5...v2.226.0-dev.6) (2024-06-11)


### Bug Fixes

* **YouTube - Spoof client:** Restore playback speed menu when spoofing to an iOS, Android TV, Android Testsuite client ([06ffb15](https://github.com/anddea/revanced-patches/commit/06ffb15d8bf5b91fa98910d975d3ad887e609789))


### Features

* **Hide ads:** Add `Close fullscreen ads` settings ([a9fc181](https://github.com/anddea/revanced-patches/commit/a9fc181507e8e56f9d29e1ab97061fec1455100a))
* **YouTube - Hide player flyout menu:** Add `Hide quality menu header` ([99af80b](https://github.com/anddea/revanced-patches/commit/99af80be0c5d84433cae983fa694e6ad48906e4a))
* **YouTube - Shorts components:** Add `Hide Super Thanks button` setting ([b0482c7](https://github.com/anddea/revanced-patches/commit/b0482c73271a8cae1c7da83153c935c061ab1431))
* **YouTube Music:** Add support version `7.04.51` ([62b19b8](https://github.com/anddea/revanced-patches/commit/62b19b8ca17aab73852ef261458a31b27fbf6748))
* **YouTube Music:** Remove `Replace Cast button` patch ([b65a118](https://github.com/anddea/revanced-patches/commit/b65a118ffab3af71822295b746b332602f2c5373))
* **YouTube:** Add `Enable OPUS codec` patch ([f4684df](https://github.com/anddea/revanced-patches/commit/f4684dfd3d46eb19844761ff7818fa691cdbc543))
* **YouTube:** Add support version `19.20.35` ([45b5c5d](https://github.com/anddea/revanced-patches/commit/45b5c5dcb5cf7c6880ee4872a994373640e5b637))

# [2.226.0-dev.5](https://github.com/anddea/revanced-patches/compare/v2.226.0-dev.4...v2.226.0-dev.5) (2024-06-05)


### Features

* **GmsCore support:** Add `Don't show again` option for battery optimization dialog ([3069354](https://github.com/anddea/revanced-patches/commit/3069354e5e736dbbebc1a85cdde2762a436f1338))

# [2.226.0-dev.4](https://github.com/anddea/revanced-patches/compare/v2.226.0-dev.3...v2.226.0-dev.4) (2024-06-01)


### Bug Fixes

* **YouTube - Custom branding icon:** Add `Revancify Yellow` to patch options ([aea7060](https://github.com/anddea/revanced-patches/commit/aea70604ae326ec86ddec5b37d03a06673292545))

# [2.226.0-dev.3](https://github.com/anddea/revanced-patches/compare/v2.226.0-dev.2...v2.226.0-dev.3) (2024-06-01)


### Features

* **Custom branding icon:** Add `Revancify Yellow` icon ([#533](https://github.com/anddea/revanced-patches/issues/533)) ([d3bdd97](https://github.com/anddea/revanced-patches/commit/d3bdd97c8afc205fca85627740d3da498afb2121))
* **YouTube - Overlay buttons:** Add content descriptions to overlay buttons for improved accessibility ([4d61417](https://github.com/anddea/revanced-patches/commit/4d6141776c6255bf4fc31173dbedd4fe9cec188f))
* **YouTube Music:** Add `Visual preferences icons` ([8672b10](https://github.com/anddea/revanced-patches/commit/8672b1001a3ccd34102261738cdeb031f97cf572))

# [2.226.0-dev.2](https://github.com/anddea/revanced-patches/compare/v2.226.0-dev.1...v2.226.0-dev.2) (2024-05-31)


### Bug Fixes

* **YouTube - Visual preferences icons:** Typo in QUIC ([409e283](https://github.com/anddea/revanced-patches/commit/409e2831b3c1ab9db1023e5f6257d4d4d327a592))

# [2.226.0-dev.1](https://github.com/anddea/revanced-patches/compare/v2.225.0...v2.226.0-dev.1) (2024-05-31)


### Bug Fixes

* **YouTube - Settings:** `CairoSettings` is applied due to A/B testing ([bad0f92](https://github.com/anddea/revanced-patches/commit/bad0f929853890eaac7a21a4faaad5cf43077f74))
* **YouTube - Spoof client:** Player gestures not working when spoofing with `Android VR` client ([0cdc4f3](https://github.com/anddea/revanced-patches/commit/0cdc4f33c98cc16f5a302f2ca46a93434165bfd3))


### Features

* **YouTube - Spoof client:** Add `Show in Stats for nerds` setting ([b287a61](https://github.com/anddea/revanced-patches/commit/b287a61e480027689ea2ef792a84dcf1c9b002ab))
* **YouTube - Spoof client:** Selectively spoof client for general video / livestreams / Shorts / fallback (unplayable video) ([d92de62](https://github.com/anddea/revanced-patches/commit/d92de62fc05ba4df1343ddf270e78bd3f4e53e58))
* **YouTube Music:** Add support versions `7.02.52` ~ `7.03.51` ([40df716](https://github.com/anddea/revanced-patches/commit/40df7164f7e465d03744b3a7e24fd8f9f1ac3584))
* **YouTube:** Remove `Spoof format stream data` patch ([35aeec3](https://github.com/anddea/revanced-patches/commit/35aeec3e12c8adb64dcfe1396980b9722cf4ccaa))

# [2.225.0](https://github.com/anddea/revanced-patches/compare/v2.224.0...v2.225.0) (2024-05-29)


### Bug Fixes

* Patching failed because of RVX CLI incompatibility ([922d364](https://github.com/anddea/revanced-patches/commit/922d36408b74dc7f9b085e656564df9f01a406ab))
* **Reddit - Hide toolbar button:** Latest version support information ([#378](https://github.com/anddea/revanced-patches/issues/378)) ([0c0752d](https://github.com/anddea/revanced-patches/commit/0c0752d6df50549578dcd0b3ea5c0288e8a6d8d0))
* **YouTube - Custom Branding Icon:** Add missing strings to prevent patch failure ([84e2cb5](https://github.com/anddea/revanced-patches/commit/84e2cb52c250fb6c2fb69bc3a0462ca880a8c9a5))
* **YouTube - Default video quality:** Fix `Skip preloaded buffer` ([fb54626](https://github.com/anddea/revanced-patches/commit/fb54626ee6c0d7b7033b796b5317f0abdd299893))
* **YouTube - Disable splash animation:** Did not work on YouTube v19.17.41+ ([d2182be](https://github.com/anddea/revanced-patches/commit/d2182be8e8feeb2640fe9aea1e90b7a265aa0d3b))
* **YouTube - Hide ads:** `Hide ads` patch does not work on YouTube 18.29.38 ([c150ab2](https://github.com/anddea/revanced-patches/commit/c150ab2be85aa56de28cbff9f32eed2a69fa8688))
* **YouTube - Hide Shorts components:** Exclude `Hide sound metadata label` and `Hide video link label` from `Hide info panel` ([4f5bdcc](https://github.com/anddea/revanced-patches/commit/4f5bdccacee834782525fdcc9367ed39106fa4a8))
* **YouTube - Return YouTube Dislike:** Dislike count sometimes not shown in Shorts ([d821384](https://github.com/anddea/revanced-patches/commit/d82138474e4a544deb5fc37ddd77b87e35b14bbe))
* **YouTube - Return YouTube Dislike:** Fix some RYD issues ([32d6c25](https://github.com/anddea/revanced-patches/commit/32d6c254ffffbc8b09bbf45890cd39488f396123))
* **YouTube - Settings Custom Name:** Fix resource files not found ([#416](https://github.com/anddea/revanced-patches/issues/416)) ([cc4566a](https://github.com/anddea/revanced-patches/commit/cc4566a5499ce7fbe95c82d4c5d27e12fc671c1b))
* **YouTube - SponsorBlock:** `Submit a new segment` button didn't work ([c7e39b3](https://github.com/anddea/revanced-patches/commit/c7e39b3312b4863085eddf6534736c40afd3691a))
* **YouTube - Spoof format stream data:** Check audio tags first ([5589897](https://github.com/anddea/revanced-patches/commit/5589897793d6a6f7e34980ed9b32d051267af48d))
* **YouTube - Spoof format stream data:** Incorrect url is used ([928b459](https://github.com/anddea/revanced-patches/commit/928b459fbd98ed5cc3b63260caef268c882f50a9))
* **YouTube - Spoof format stream data:** Some Uris are not hooked ([e682654](https://github.com/anddea/revanced-patches/commit/e6826546533a2c1adb767b29875663291362fab0))
* **YouTube - Spoof test client:** Spoofing does not work correctly when the `Spoof app version` setting is turned on ([33292a0](https://github.com/anddea/revanced-patches/commit/33292a07279602ab7f8e35fd9a23c5172a4b9b9a))
* **Youtube - Tablet Miniplayer:** Broken controls ([#386](https://github.com/anddea/revanced-patches/issues/386)) ([1b60113](https://github.com/anddea/revanced-patches/commit/1b601130b5bcb3dfa03f590fbc512dbf6a4b841d))
* **YouTube - Translations:** Remove duplicates caused error ([5e904c0](https://github.com/anddea/revanced-patches/commit/5e904c005cb881e8113eb7d41a87c7e738620eb6))
* **YouTube - Video playback:** Default video quality does not apply to Shorts ([eb53500](https://github.com/anddea/revanced-patches/commit/eb53500fb6dc5f07bb36bb6abf531ee61545419f))
* **YouTube Music - Hide ads:** `Hide fullscreen ads` setting also closes non-ad dialogs ([8d03e3f](https://github.com/anddea/revanced-patches/commit/8d03e3f99d40410def975db79761bfb00c56fa01))
* **YouTube:** `Ambient mode control` patch does not work correctly on certain versions ([0f9f79e](https://github.com/anddea/revanced-patches/commit/0f9f79e5c4e7645ae9d788f92a966b59043b5c52))
* **YouTube:** Fix app crashing for some people by reverting fix Shorts looping for some people ([a6f5dd5](https://github.com/anddea/revanced-patches/commit/a6f5dd5d997bd25c8bac130ed5135e57fc74bd9f))
* **YouTube:** Separate `Hide info panels` and `Hide Shorts info panels` ([808d3fb](https://github.com/anddea/revanced-patches/commit/808d3fb89cb27a2d317be2d1f54933aef95b32dc))
* **YouTube:** Speed toast showed fixed value on reset ([2aae719](https://github.com/anddea/revanced-patches/commit/2aae7197aa517f36f0d614b7b419382191d9f1e8))
* **YT Music - Translations:** Use correct resource directory ([78667fa](https://github.com/anddea/revanced-patches/commit/78667fa54654fc68d26042c45cdbb9f5f0ccc187))


### Features

* Refactor and match ReVanced and inotia ([5b4dca0](https://github.com/anddea/revanced-patches/commit/5b4dca03970f887f6caaf3da072ff77276754a61))
* **YouTube - Collapse Button:** Hide collapse button margin ([#415](https://github.com/anddea/revanced-patches/issues/415)) ([6419978](https://github.com/anddea/revanced-patches/commit/6419978ce76fa48cbf157bf4a752af7c291a63c8))
* **YouTube - Force snackbar theme:** Add options for corner radius, background and stroke colors ([eafb7b2](https://github.com/anddea/revanced-patches/commit/eafb7b222c2a39ff2a301a3975838e3e675529a8))
* **YouTube - Fullscreen components:** `Hide related videos in quick actions` setting has been merged into the `Hide related video overlay` setting ([bdcee27](https://github.com/anddea/revanced-patches/commit/bdcee27c001b3e738c7c7c7dde3c7c5888be14d7))
* **YouTube - Hide layout components:** Add `Hide videos based on duration` ([ebd6955](https://github.com/anddea/revanced-patches/commit/ebd69550544d5446bdd98a4257912bd18ec478ef))
* **YouTube - Hide layout components:** Add an option to hide videos with views greater than specified value ([98c2f99](https://github.com/anddea/revanced-patches/commit/98c2f9942dd03f48aee00013307533430306152f))
* **YouTube - Hide shorts components:** Add separate option to hide in player ([7b60297](https://github.com/anddea/revanced-patches/commit/7b60297b0ed5096a9f7533837691d96df4809630))
* **YouTube - Hide shorts components:** Hide comments button if disabled or with label "0" ([299e20b](https://github.com/anddea/revanced-patches/commit/299e20b774408d6f8ec9dc3c6e4274cf43db0bc5))
* **YouTube - Overlay buttons:** Add `Rounded` (old curvy) buttons ([73ab950](https://github.com/anddea/revanced-patches/commit/73ab950ce251e673860826cf32239c451de64122))
* **YouTube - Overlay buttons:** Add `Whitelist` overlay button ([358af9e](https://github.com/anddea/revanced-patches/commit/358af9ee3914bb6912c8f56934cc0d8418a52ce8))
* **YouTube - Player components:** Add setting toggle for `Hide suggested video end screen` ([f4a9c22](https://github.com/anddea/revanced-patches/commit/f4a9c221e128e399e9667b3474d542b84ba9252e))
* **YouTube - Settings:** Add custom name for Extended preference ([#389](https://github.com/anddea/revanced-patches/issues/389)) ([8804b92](https://github.com/anddea/revanced-patches/commit/8804b924ac5db841e458e62cfe69be8424e3b968))
* **YouTube - Settings:** Add search bar for settings ([85cf0c0](https://github.com/anddea/revanced-patches/commit/85cf0c016a20b4fb67c0a7aa1176fdce87d3ad48))
* **YouTube - Spoof format stream data:** improve hook method, fetch to `ANDROID_TESTSUITE` client ([5a066dd](https://github.com/anddea/revanced-patches/commit/5a066ddafcfa459e5b2870bf4f307292e490a070))
* **YouTube - Toolbar components:** Remove `Hide trending searches` setting ([5d2e732](https://github.com/anddea/revanced-patches/commit/5d2e732b20f19fb95b9f91fe9d3409395543586c))
* **YouTube - Translations:** Add compile time option to select app languages ([6356ddc](https://github.com/anddea/revanced-patches/commit/6356ddc5d082c17f39b4f5cf92c2a31a5295aeed))
* **YouTube - Translations:** Add compile time option to select custom language file ([a65679e](https://github.com/anddea/revanced-patches/commit/a65679e2c345065b7fa96fa62f0901085cd3472d))
* **YouTube - Translations:** Add compile time option to select languages ([046a05e](https://github.com/anddea/revanced-patches/commit/046a05e5697b8a7f531e709803e9cb5709e5bbc3))
* **YouTube - Translations:** Update `Chinese Simplified` ([#471](https://github.com/anddea/revanced-patches/issues/471)) ([eb2fe8e](https://github.com/anddea/revanced-patches/commit/eb2fe8ec894ec6d0397ad06bbe7ad71f554dafcd))
* **YouTube - Translations:** Update `Chinese Simplified` ([#492](https://github.com/anddea/revanced-patches/issues/492)) ([e1113d9](https://github.com/anddea/revanced-patches/commit/e1113d91cc8af769988fc3a8c2df3062b06a7f3b))
* **YouTube - Translations:** Update `Chinese Simplified` ([#503](https://github.com/anddea/revanced-patches/issues/503)) ([ee4324b](https://github.com/anddea/revanced-patches/commit/ee4324bf39dfd2eca62044461cb3d7e845ab17d7))
* **YouTube - Translations:** Update `Chinese Traditional` ([#501](https://github.com/anddea/revanced-patches/issues/501)) ([0167c5d](https://github.com/anddea/revanced-patches/commit/0167c5d01d5974af16fc4d2a3fe3a5d0f3a5018d))
* **YouTube - Translations:** Update `Greek` ([#374](https://github.com/anddea/revanced-patches/issues/374)) ([5af0858](https://github.com/anddea/revanced-patches/commit/5af085861592182d23cfe5a451a41a5b70e9f908))
* **YouTube - Translations:** Update `Japanese` ([#457](https://github.com/anddea/revanced-patches/issues/457)) ([b993a5d](https://github.com/anddea/revanced-patches/commit/b993a5dc39380bb54e1b1dcac76cb94a2fa58394))
* **YouTube - Translations:** Update `Japanese` ([#467](https://github.com/anddea/revanced-patches/issues/467)) ([860073b](https://github.com/anddea/revanced-patches/commit/860073b48384dfcbedaf8de7e4f36261fa3e436f))
* **YouTube - Translations:** Update `Japanese` ([#504](https://github.com/anddea/revanced-patches/issues/504)) ([39a1863](https://github.com/anddea/revanced-patches/commit/39a1863cedbdc700fb70b38dd1e04475c539fdee))
* **YouTube - Translations:** Update `Korean` ([#464](https://github.com/anddea/revanced-patches/issues/464)) ([0770f09](https://github.com/anddea/revanced-patches/commit/0770f0944be9cc6bf26cd1218e056dade2990b83))
* **YouTube - Translations:** Update `Spanish` ([#436](https://github.com/anddea/revanced-patches/issues/436)) ([6e384d3](https://github.com/anddea/revanced-patches/commit/6e384d39ea8472b8f103045bb93f7e7bba80c668))
* **YouTube - Translations:** Update `Ukrainian` ([#400](https://github.com/anddea/revanced-patches/issues/400)) ([67c2895](https://github.com/anddea/revanced-patches/commit/67c289576459971d004e1cbb2d2b773918895d73))
* **YouTube - Translations:** Update `Ukrainian` ([#474](https://github.com/anddea/revanced-patches/issues/474)) ([70d9386](https://github.com/anddea/revanced-patches/commit/70d9386b3eb1a4774f9f3f2f394d3d02d29bea90))
* **YouTube - Translations:** Update `Ukrainian` ([#499](https://github.com/anddea/revanced-patches/issues/499)) ([2ec3c02](https://github.com/anddea/revanced-patches/commit/2ec3c02a4fd9a5280f621bfd065be53fe79a0a17))
* **YouTube - VIsual preferences icons:** Add icons to `Player buttons` ([a07b8ec](https://github.com/anddea/revanced-patches/commit/a07b8ecd1184cc54d5c8bb0ae316496e62b27a42))
* **YouTube - Visual preferences icons:** Added more icons ([9dd62ce](https://github.com/anddea/revanced-patches/commit/9dd62ceacaeca8ab1b0b7c7c221e2cebc19a563f))
* **YouTube Music - Player components:** Add `Enable black player background` settings ([c91be5a](https://github.com/anddea/revanced-patches/commit/c91be5a30b99bd46638f8a179c835c89e5c67a1f))
* **YouTube Music - Player components:** Add `Hide audio video switch toggle` setting ([9611f38](https://github.com/anddea/revanced-patches/commit/9611f38db290099f041eefe33896c423e1a1fecc))
* **YouTube Music:** Add support versions `7.01.53` - `7.02.51` ([71019ab](https://github.com/anddea/revanced-patches/commit/71019abba8c66f323b4cc948364bfa2a8d4c7fc8))
* **YouTube:** Add `Force disable Shorts dim` ([8a529ff](https://github.com/anddea/revanced-patches/commit/8a529ffe2efea270348d27d8c1970b02c12adea5))
* **YouTube:** Add `Force snackbar theme` ([2606187](https://github.com/anddea/revanced-patches/commit/2606187a0dca6fa3390a4d66931d70c927e893c9))
* **YouTube:** Add `Spoof client` patch ([5161192](https://github.com/anddea/revanced-patches/commit/5161192ba2fbd3b25e081e573bf4428ec0d1b6c1))
* **YouTube:** Add support versions `19.19.39` - `19.20.34` ([ee43c3e](https://github.com/anddea/revanced-patches/commit/ee43c3e25e1926e9963b9866bdb0c9e8bfe00a42))
* **YouTube:** Hide live chat replay button/label in fullscreen ([0cd9b96](https://github.com/anddea/revanced-patches/commit/0cd9b96c70a1eb5e17d9b3ee6ca81ce313a89eee))
* **YouTube:** Missing patches in the new RVX code ([#488](https://github.com/anddea/revanced-patches/issues/488)) ([3106111](https://github.com/anddea/revanced-patches/commit/310611110a198b7126b5f8037ccddbface263dc3))
* **YouTube:** Remove `Spoof test client` patch ([379e2ed](https://github.com/anddea/revanced-patches/commit/379e2ed903c537b674257251d71a132606ebf6b5))
* **YT Music - Translations:** Add compile time options to select custom language, RVX and app languages ([074d3e2](https://github.com/anddea/revanced-patches/commit/074d3e22c3a16e5c71ea6c7d514bfc11b4576406))


### Reverts

* default landscape mode timeout ([0d91401](https://github.com/anddea/revanced-patches/commit/0d914015accf4ef8a8d98fc607aead33620460ff))

# [2.225.0-dev.25](https://github.com/anddea/revanced-patches/compare/v2.225.0-dev.24...v2.225.0-dev.25) (2024-05-28)


### Bug Fixes

* **YouTube - Translations:** Remove duplicates caused error ([5e904c0](https://github.com/anddea/revanced-patches/commit/5e904c005cb881e8113eb7d41a87c7e738620eb6))

# [2.225.0-dev.24](https://github.com/anddea/revanced-patches/compare/v2.225.0-dev.23...v2.225.0-dev.24) (2024-05-28)


### Bug Fixes

* **YouTube - Disable splash animation:** Did not work on YouTube v19.17.41+ ([d2182be](https://github.com/anddea/revanced-patches/commit/d2182be8e8feeb2640fe9aea1e90b7a265aa0d3b))
* **YouTube - SponsorBlock:** `Submit a new segment` button didn't work ([c7e39b3](https://github.com/anddea/revanced-patches/commit/c7e39b3312b4863085eddf6534736c40afd3691a))


### Features

* **YouTube - Player components:** Add setting toggle for `Hide suggested video end screen` ([f4a9c22](https://github.com/anddea/revanced-patches/commit/f4a9c221e128e399e9667b3474d542b84ba9252e))
* **YouTube Music - Player components:** Add `Enable black player background` settings ([c91be5a](https://github.com/anddea/revanced-patches/commit/c91be5a30b99bd46638f8a179c835c89e5c67a1f))

# [2.225.0-dev.23](https://github.com/anddea/revanced-patches/compare/v2.225.0-dev.22...v2.225.0-dev.23) (2024-05-27)


### Bug Fixes

* **YT Music - Translations:** Use correct resource directory ([78667fa](https://github.com/anddea/revanced-patches/commit/78667fa54654fc68d26042c45cdbb9f5f0ccc187))

# [2.225.0-dev.22](https://github.com/anddea/revanced-patches/compare/v2.225.0-dev.21...v2.225.0-dev.22) (2024-05-27)


### Features

* **YouTube - Fullscreen components:** `Hide related videos in quick actions` setting has been merged into the `Hide related video overlay` setting ([bdcee27](https://github.com/anddea/revanced-patches/commit/bdcee27c001b3e738c7c7c7dde3c7c5888be14d7))
* **YouTube - Overlay buttons:** Add `Whitelist` overlay button ([358af9e](https://github.com/anddea/revanced-patches/commit/358af9ee3914bb6912c8f56934cc0d8418a52ce8))
* **YouTube - Toolbar components:** Remove `Hide trending searches` setting ([5d2e732](https://github.com/anddea/revanced-patches/commit/5d2e732b20f19fb95b9f91fe9d3409395543586c))
* **YouTube Music:** Add support versions `7.01.53` - `7.02.51` ([71019ab](https://github.com/anddea/revanced-patches/commit/71019abba8c66f323b4cc948364bfa2a8d4c7fc8))
* **YouTube:** Add `Spoof client` patch ([5161192](https://github.com/anddea/revanced-patches/commit/5161192ba2fbd3b25e081e573bf4428ec0d1b6c1))
* **YouTube:** Add support versions `19.19.39` - `19.20.34` ([ee43c3e](https://github.com/anddea/revanced-patches/commit/ee43c3e25e1926e9963b9866bdb0c9e8bfe00a42))
* **YouTube:** Remove `Spoof test client` patch ([379e2ed](https://github.com/anddea/revanced-patches/commit/379e2ed903c537b674257251d71a132606ebf6b5))

# [2.225.0-dev.21](https://github.com/anddea/revanced-patches/compare/v2.225.0-dev.20...v2.225.0-dev.21) (2024-05-21)


### Features

* **YouTube - Translations:** Update `Chinese Simplified` ([#503](https://github.com/anddea/revanced-patches/issues/503)) ([ee4324b](https://github.com/anddea/revanced-patches/commit/ee4324bf39dfd2eca62044461cb3d7e845ab17d7))
* **YouTube - Translations:** Update `Chinese Traditional` ([#501](https://github.com/anddea/revanced-patches/issues/501)) ([0167c5d](https://github.com/anddea/revanced-patches/commit/0167c5d01d5974af16fc4d2a3fe3a5d0f3a5018d))
* **YouTube - Translations:** Update `Japanese` ([#504](https://github.com/anddea/revanced-patches/issues/504)) ([39a1863](https://github.com/anddea/revanced-patches/commit/39a1863cedbdc700fb70b38dd1e04475c539fdee))

# [2.225.0-dev.20](https://github.com/anddea/revanced-patches/compare/v2.225.0-dev.19...v2.225.0-dev.20) (2024-05-20)


### Features

* **YouTube:** Missing patches in the new RVX code ([#488](https://github.com/anddea/revanced-patches/issues/488)) ([3106111](https://github.com/anddea/revanced-patches/commit/310611110a198b7126b5f8037ccddbface263dc3))

# [2.225.0-dev.19](https://github.com/anddea/revanced-patches/compare/v2.225.0-dev.18...v2.225.0-dev.19) (2024-05-20)


### Features

* **YouTube - Translations:** Update `Ukrainian` ([#499](https://github.com/anddea/revanced-patches/issues/499)) ([2ec3c02](https://github.com/anddea/revanced-patches/commit/2ec3c02a4fd9a5280f621bfd065be53fe79a0a17))

# [2.225.0-dev.18](https://github.com/anddea/revanced-patches/compare/v2.225.0-dev.17...v2.225.0-dev.18) (2024-05-20)


### Features

* **YouTube - Settings:** Add search bar for settings ([85cf0c0](https://github.com/anddea/revanced-patches/commit/85cf0c016a20b4fb67c0a7aa1176fdce87d3ad48))


### Reverts

* default landscape mode timeout ([0d91401](https://github.com/anddea/revanced-patches/commit/0d914015accf4ef8a8d98fc607aead33620460ff))

# [2.225.0-dev.17](https://github.com/anddea/revanced-patches/compare/v2.225.0-dev.16...v2.225.0-dev.17) (2024-05-19)


### Features

* **YouTube - Translations:** Update `Chinese Simplified` ([#492](https://github.com/anddea/revanced-patches/issues/492)) ([e1113d9](https://github.com/anddea/revanced-patches/commit/e1113d91cc8af769988fc3a8c2df3062b06a7f3b))

# [2.225.0-dev.16](https://github.com/anddea/revanced-patches/compare/v2.225.0-dev.15...v2.225.0-dev.16) (2024-05-18)


### Bug Fixes

* **YouTube - Custom Branding Icon:** Add missing strings to prevent patch failure ([84e2cb5](https://github.com/anddea/revanced-patches/commit/84e2cb52c250fb6c2fb69bc3a0462ca880a8c9a5))

# [2.225.0-dev.15](https://github.com/anddea/revanced-patches/compare/v2.225.0-dev.14...v2.225.0-dev.15) (2024-05-17)


### Features

* **YouTube - Translations:** Add compile time option to select app languages ([6356ddc](https://github.com/anddea/revanced-patches/commit/6356ddc5d082c17f39b4f5cf92c2a31a5295aeed))
* **YT Music - Translations:** Add compile time options to select custom language, RVX and app languages ([074d3e2](https://github.com/anddea/revanced-patches/commit/074d3e22c3a16e5c71ea6c7d514bfc11b4576406))

# [2.225.0-dev.14](https://github.com/anddea/revanced-patches/compare/v2.225.0-dev.13...v2.225.0-dev.14) (2024-05-16)


### Features

* **YouTube - Translations:** Update `Ukrainian` ([#474](https://github.com/anddea/revanced-patches/issues/474)) ([70d9386](https://github.com/anddea/revanced-patches/commit/70d9386b3eb1a4774f9f3f2f394d3d02d29bea90))

# [2.225.0-dev.13](https://github.com/anddea/revanced-patches/compare/v2.225.0-dev.12...v2.225.0-dev.13) (2024-05-16)


### Bug Fixes

* **YouTube:** Speed toast showed fixed value on reset ([2aae719](https://github.com/anddea/revanced-patches/commit/2aae7197aa517f36f0d614b7b419382191d9f1e8))

# [2.225.0-dev.12](https://github.com/anddea/revanced-patches/compare/v2.225.0-dev.11...v2.225.0-dev.12) (2024-05-16)


### Bug Fixes

* **YouTube - Hide ads:** `Hide ads` patch does not work on YouTube 18.29.38 ([c150ab2](https://github.com/anddea/revanced-patches/commit/c150ab2be85aa56de28cbff9f32eed2a69fa8688))
* **YouTube - Return YouTube Dislike:** Dislike count sometimes not shown in Shorts ([d821384](https://github.com/anddea/revanced-patches/commit/d82138474e4a544deb5fc37ddd77b87e35b14bbe))
* **YouTube - Spoof format stream data:** Check audio tags first ([5589897](https://github.com/anddea/revanced-patches/commit/5589897793d6a6f7e34980ed9b32d051267af48d))
* **YouTube - Spoof format stream data:** Incorrect url is used ([928b459](https://github.com/anddea/revanced-patches/commit/928b459fbd98ed5cc3b63260caef268c882f50a9))
* **YouTube - Spoof format stream data:** Some Uris are not hooked ([e682654](https://github.com/anddea/revanced-patches/commit/e6826546533a2c1adb767b29875663291362fab0))
* **YouTube - Spoof test client:** Spoofing does not work correctly when the `Spoof app version` setting is turned on ([33292a0](https://github.com/anddea/revanced-patches/commit/33292a07279602ab7f8e35fd9a23c5172a4b9b9a))
* **YouTube - Video playback:** Default video quality does not apply to Shorts ([eb53500](https://github.com/anddea/revanced-patches/commit/eb53500fb6dc5f07bb36bb6abf531ee61545419f))
* **YouTube Music - Hide ads:** `Hide fullscreen ads` setting also closes non-ad dialogs ([8d03e3f](https://github.com/anddea/revanced-patches/commit/8d03e3f99d40410def975db79761bfb00c56fa01))
* **YouTube:** `Ambient mode control` patch does not work correctly on certain versions ([0f9f79e](https://github.com/anddea/revanced-patches/commit/0f9f79e5c4e7645ae9d788f92a966b59043b5c52))


### Features

* **YouTube - Spoof format stream data:** improve hook method, fetch to `ANDROID_TESTSUITE` client ([5a066dd](https://github.com/anddea/revanced-patches/commit/5a066ddafcfa459e5b2870bf4f307292e490a070))
* **YouTube - Translations:** Update `Chinese Simplified` ([#471](https://github.com/anddea/revanced-patches/issues/471)) ([eb2fe8e](https://github.com/anddea/revanced-patches/commit/eb2fe8ec894ec6d0397ad06bbe7ad71f554dafcd))
* **YouTube - Translations:** Update `Japanese` ([#467](https://github.com/anddea/revanced-patches/issues/467)) ([860073b](https://github.com/anddea/revanced-patches/commit/860073b48384dfcbedaf8de7e4f36261fa3e436f))
* **YouTube - Translations:** Update `Korean` ([#464](https://github.com/anddea/revanced-patches/issues/464)) ([0770f09](https://github.com/anddea/revanced-patches/commit/0770f0944be9cc6bf26cd1218e056dade2990b83))
* **YouTube Music - Player components:** Add `Hide audio video switch toggle` setting ([9611f38](https://github.com/anddea/revanced-patches/commit/9611f38db290099f041eefe33896c423e1a1fecc))

# [2.225.0-dev.11](https://github.com/anddea/revanced-patches/compare/v2.225.0-dev.10...v2.225.0-dev.11) (2024-05-14)


### Features

* **YouTube - Translations:** Add compile time option to select custom language file ([a65679e](https://github.com/anddea/revanced-patches/commit/a65679e2c345065b7fa96fa62f0901085cd3472d))
* **YouTube - Translations:** Add compile time option to select languages ([046a05e](https://github.com/anddea/revanced-patches/commit/046a05e5697b8a7f531e709803e9cb5709e5bbc3))
* **YouTube - Translations:** Update `Greek` ([#374](https://github.com/anddea/revanced-patches/issues/374)) ([5af0858](https://github.com/anddea/revanced-patches/commit/5af085861592182d23cfe5a451a41a5b70e9f908))
* **YouTube - Translations:** Update `Japanese` ([#457](https://github.com/anddea/revanced-patches/issues/457)) ([b993a5d](https://github.com/anddea/revanced-patches/commit/b993a5dc39380bb54e1b1dcac76cb94a2fa58394))
* **YouTube - Translations:** Update `Spanish` ([#436](https://github.com/anddea/revanced-patches/issues/436)) ([6e384d3](https://github.com/anddea/revanced-patches/commit/6e384d39ea8472b8f103045bb93f7e7bba80c668))
* **YouTube - Translations:** Update `Ukrainian` ([#400](https://github.com/anddea/revanced-patches/issues/400)) ([67c2895](https://github.com/anddea/revanced-patches/commit/67c289576459971d004e1cbb2d2b773918895d73))
* **YouTube - VIsual preferences icons:** Add icons to `Player buttons` ([a07b8ec](https://github.com/anddea/revanced-patches/commit/a07b8ecd1184cc54d5c8bb0ae316496e62b27a42))

# [2.225.0-dev.10](https://github.com/anddea/revanced-patches/compare/v2.225.0-dev.9...v2.225.0-dev.10) (2024-05-12)


### Features

* Refactor and match ReVanced and inotia ([5b4dca0](https://github.com/anddea/revanced-patches/commit/5b4dca03970f887f6caaf3da072ff77276754a61))
* **YouTube - Visual preferences icons:** Added more icons ([9dd62ce](https://github.com/anddea/revanced-patches/commit/9dd62ceacaeca8ab1b0b7c7c221e2cebc19a563f))
