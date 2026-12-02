# Native screenshot provenance

Producer: BankBrowseBehavior; Windows native JavaFX 21.0.9 Stage, actual production FXML/controllers/CSS inside existing shell/sidebar. Scene.snapshot captures pixels from a shown Stage; no mockup, HTML, WebView or image generation. HTTP loopback fixture data only, marked in the shell. The three requested dimensions describe outer Stage size, including Windows decorations. PNGs contain the client scene, so their dimensions are smaller. No screenshot proves a DEV/PostgreSQL session.

States: all, detail (10 choices), no-results, error (HTTP503 with retained snapshot), large-data (62 subjects / 1,004 questions). Scroll position may leave only part of a row visible, as with native scrolling. Reproduce with `gradlew.bat :quizai-admin:bankBrowseBehaviorTest` using Java21.

| PNG | Captured scene | SHA-256 |
|---|---|---|
| [fixture-all-1024x720.png](screenshots/fixture-all-1024x720.png) | 1008×681 | `18d90d3bcea8d1d91eecbd329d6604ebb0a3401e40a87ac6ee2ac84de6adc48f` |
| [fixture-all-1280x800.png](screenshots/fixture-all-1280x800.png) | 1264×761 | `745d548ec0fe61acb86387201a3194f16075b5db14c5f90a0e61fa89d21690fc` |
| [fixture-all-1920x1080.png](screenshots/fixture-all-1920x1080.png) | 1904×1041 | `da5299f61291e57d3fa4a3734ac933a3389a2a79e80b87d92975ea102e292851` |
| [fixture-detail-1024x720.png](screenshots/fixture-detail-1024x720.png) | 1008×681 | `243ba0f8cd1bdb0c2544798b7260ccd728cdbce50f345f7bc3f9ec04b4ab9760` |
| [fixture-detail-1280x800.png](screenshots/fixture-detail-1280x800.png) | 1264×761 | `d1c0a8fb1ee020c9291ae86d33fd77cbbf95a08dd0624e4ae6285456b7c0fd4a` |
| [fixture-detail-1920x1080.png](screenshots/fixture-detail-1920x1080.png) | 1904×1041 | `a5c755e0d768fd23cd566e5bb0433de94710dcc163a173a4c97f07c15291e197` |
| [fixture-error-1024x720.png](screenshots/fixture-error-1024x720.png) | 1008×681 | `21e1e186096debf345d3e190d8f795a898c404e584294fc6ba91ffb255cdd544` |
| [fixture-error-1280x800.png](screenshots/fixture-error-1280x800.png) | 1264×761 | `7b814248ac4e0a3b3153ff3d4b4df419e7fb71db184cdd799fe0b61a46fa4618` |
| [fixture-error-1920x1080.png](screenshots/fixture-error-1920x1080.png) | 1904×1041 | `bb2cd8559757218d03f18c1e75b7adba9bc6172796850c748c917faf4045588b` |
| [fixture-large-data-1024x720.png](screenshots/fixture-large-data-1024x720.png) | 1008×681 | `21474dca45e0afe0c1165adc39917f3ddbb2f99fe626ae6d3265ce1e61cf03aa` |
| [fixture-large-data-1280x800.png](screenshots/fixture-large-data-1280x800.png) | 1264×761 | `b8caf58ace980c000b0fc599e718c36b57bea4138c1db162948d93fedf51bfca` |
| [fixture-large-data-1920x1080.png](screenshots/fixture-large-data-1920x1080.png) | 1904×1041 | `1f68659e35992e1edb7e3c28f28d3e77e158f6f8aeef1162dbe91d1b8832583a` |
| [fixture-no-results-1024x720.png](screenshots/fixture-no-results-1024x720.png) | 1008×681 | `d29a6382607080530cb51776f1f1e6083036f2f71a657134773cfe5216bda364` |
| [fixture-no-results-1280x800.png](screenshots/fixture-no-results-1280x800.png) | 1264×761 | `c0696306c993c0ccf5dba1e45da4881a92eba228e8d646bb753a6c092440b7df` |
| [fixture-no-results-1920x1080.png](screenshots/fixture-no-results-1920x1080.png) | 1904×1041 | `2eb64e0f54b90374ccfafc3fa1519c285b4dd73f1786b5f44c9ffe8f15102e97` |
