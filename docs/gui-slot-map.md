# GUI slot map

Slots are zero-based. `B` is a bed control, `D` its paired dye, `S` the separator, `H` the header, `I` the information book, `E` entitlement details, `$` purchase, `<`/`>` navigation and `#` border/fill.

## Four-row menu (original-confirmed geometry)

```text
00 #  #  #  #  H  #  #  #  # 08
09 #  B  B  B  S  B  B  B  # 17
18 #  D  D  D  S  D  D  D  # 26
27 <  #  E  #  I  #  $  #  > 35
```

- Home bed slots: `10, 11, 12, 14, 15, 16`
- Paired dye slots: `19, 20, 21, 23, 24, 25`
- Separators: `13, 22`
- Header: `4`; bottom info: `31`
- Entitlement `29` and purchase `33` are later-version inferred placements.

## Six-row menu (original-confirmed geometry)

```text
00 #  #  #  #  H  #  #  #  # 08
09 #  B  B  B  S  B  B  B  # 17
18 #  D  D  D  S  D  D  D  # 26
27 #  B  B  B  S  B  B  B  # 35
36 #  D  D  D  S  D  D  D  # 44
45 <  #  E  #  I  #  $  #  > 53
```

- Additional bed slots: `28, 29, 30, 32, 33, 34`
- Additional dye slots: `37, 38, 39, 41, 42, 43`
- Separators: `13, 22, 31, 40`
- Header: `4`; bottom info: `49`
- Entitlement `47` and purchase `51` are later-version inferred placements.

## Delete confirmation (JAR confirmed)

```text
00 #  #  #  #  #  #  #  #  # 08
09 #  N  N  #  I  #  Y  Y  # 17
18 #  #  #  #  #  #  #  #  # 26
```

Cancel is `10/11`, selected-home information is `13`, and confirm is `15/16`.

## Edit menu (later-version inferred)

Current-location capture is `10`, coordinate/rotation chat entry is `12`, staged summary is `13`, Save is `15`, and Cancel is `16`. Closing or cancelling does not mutate the live home.
