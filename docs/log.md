# Log: date | who | step or ticket | time | problems
2026-12-14 | Fatima Zohra | step 1 grilling | 1h | agent skipped confirming the screen plan at first
2026-12-15 | Fatima Zohra | T1 #11 | 15 min agent + verification | agent changed git user config and ran only tests, not the real app; commit author fixed
2026-12-15 | Fatima Zohra | T2 #12 | 35 min agent + verification | found an open redirect in the user switcher during diff review; first fix still accepted // paths, second fix with failing tests first
2026-12-16 | Fatima Zohra | T3 #13 | 15 min agent + verification | slices 2-5 were green at first run; manual mutations of the role rule and of the 09:00 boundary were caught by the tests; git dubious ownership error fixed with safe.directory
2026-12-16 | Fatima Zohra | CI fix after T3 | 40 min | CI failed on main with Java 21: test clocks built from a UTC instant; reproduced locally with Java 21; fixed by building clocks from campus local time (tests only); lesson: run tests with the CI's Java version
