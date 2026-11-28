## Summary


## Checklist

Before submitting this PR, confirm:

- [ ] I avoided unrelated refactors.
- [ ] I respected module dependency boundaries.
- [ ] I did not move low-level data access into UI.
- [ ] I did not introduce unnecessary dependencies.
- [ ] I ran the smallest relevant validation command.
- [ ] I documented any validation that could not be run.
- [ ] I listed risks or compatibility concerns.

## Validation

Commands run:

```bash
./gradlew ...
```

Results:

```text
...
```

Commands not run:

```text
...
```

Reason:

```text
...
```

## Risk Notes

Mention any risk areas:

- API compatibility
- Database migration
- Playback behavior
- TV focus behavior
- Resource/i18n behavior
- Performance
- Binary size
