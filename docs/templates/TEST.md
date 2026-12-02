# Test: [condition] → [expected result]

- **Contract:** What must the user or caller observe? Which regression would
  this test catch? Name the condition and the outcome in the test method.
- **Smallest useful layer:** Pure rule → JUnit4; real file/protocol boundary →
  temporary files or loopback; Android lifecycle, focus and rendering →
  native. Don't replace an Android check with a test of a mock.
- **Cases:** Normal outcome, relevant edge and failure; add cancellation,
  replacement or cleanup only when the feature owns it. Assert the outcome
  and preserved state, not just that nothing crashed.
- **Arrange → act → assert:** Use small fixtures, call the real public or
  package boundary and check an exact result. For async tests, drive
  completion with a signal; release held work on failure too.
- **Evidence:** Record the command, result, failed/skipped cases and why.
  For a regression test, show that reversing the fix breaks the assertion.

```java
@Test
public void upFromFirstRowGoesToSearchPill() {
    int focused = 5; // Last tile in the first row of a six-column grid.
    int target = HomeFocus.target(focused, 6, 8, Grid.UP, false);
    assertEquals(HomeFocus.SEARCH_PILL, target);
}
```

Run [quick, medium or full](../TESTING.md#verification-phases) based on the
change. Keep broader tests when they catch a different failure. Don't drop
assertions or retry until green to make a run look faster.
