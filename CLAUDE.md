# Mindustry MCP — AI Guide

You are connected to a Mindustry game via MCP tools. This guide covers everything you need to effectively use them.

## Quick Start

1. Call `game_connect` to connect to a running Mindustry instance
2. Call `logic_blocks_list` to see all logic blocks on the map
3. Call `processor_write` to write mlog code into a processor
4. Call `message_read` to see processor output on message blocks

## Available Tools

### Offline (no game connection needed)
- `mlog_reference` — query mlog instruction docs (e.g. query="op", "sensor", "flow", "processors")
- `mlog_validate` — check mlog code for errors before writing
- `mlog_generate` — get code templates (sorter, turret-control, unit-mine, display-text, resource-monitor, unit-patrol)
- `schematic_create` — create .msch schematics as base64 (importable in-game)
- `schematic_read` — parse a base64 schematic
- `schematic_add_processor` — add processor to existing schematic

### Online (requires `game_connect` first)
- `game_connect` / `game_disconnect` — manage connection (default localhost:9876)
- `game_status` — map name, wave, resources, unit count
- `game_sensor` — read block property at (x,y) — e.g. @health, @copper, @totalItems
- `logic_blocks_list` — find ALL logic blocks: processors, messages, memory cells, switches, displays
- `processor_list` — list processors with code info
- `processor_read` — read code + links from a processor
- `processor_write` — write mlog code to a processor (preserves existing links)
- `message_read` — read text content from a message block

## Connection drops frequently
The TCP connection may drop between tool calls. Always call `game_connect` again if you get a "Connection error: null". This is normal.

## mlog (Mindustry Logic) — Essential Knowledge

mlog is an assembly-like language for in-game processors. Each line is one instruction.

### Core Instructions

```
set variable value              # assign value
op add result a b               # math: result = a + b
print "text"                    # append to print buffer
print variable                  # append variable value
printflush messageBlock         # flush print buffer to a message block
getlink block index             # get linked block by index (0-based)
sensor result block @property   # read property from block/unit
read result cell index          # read from memory cell at index
write value cell index          # write to memory cell at index
jump addr condition a b         # conditional jump (line numbers are 0-indexed)
end                             # restart from line 0
```

### Important: jump addresses are 0-indexed line numbers
Every line of mlog code is numbered starting from 0. Jump targets must be exact line numbers. **Miscounted jump addresses are the #1 source of bugs.** Always count lines carefully.

Example pattern for conditional print (positive = green, negative = red):
```
print resourceValue          # line N
jump N+3 lessThan delta 0    # if negative, skip green, go to red
print " [green]+"            # line N+2 (positive case)
jump N+4 always 0 0          # skip red section
print " [red]"               # line N+3 (negative case)
print delta                  # line N+4 (both cases print value)
```

### Unit commands require `ubind` first
`ulocate` and `ucontrol` operate on the BOUND unit. You must call `ubind @unitType` before using them:
```
ubind @flare
ulocate building core false @copper cx cy found core
```
Without `ubind`, all unit-related commands return null.

### `ulocate` enemy parameter
- `ulocate building core false ...` — find YOUR team's buildings
- `ulocate building core true ...` — find ENEMY buildings
The `false`/`true` parameter controls friend/enemy. Almost always use `false`.

### Linking blocks
Processors connect to nearby blocks via "links". Use `getlink block index` to access them.

When writing code, you do NOT know the link order in advance. Two approaches:

**Approach 1: Read links first, use known order**
```
# Call processor_read to see link names and indices, then:
getlink core 0      # if you know link 0 is the core
getlink msg 1       # if you know link 1 is a message
```

**Approach 2: Auto-detect by type (robust)**
```
set i 0
getlink block i
jump DONE equal block null
sensor type block @type
jump FOUND_CORE notEqual type @core-nucleus
# ... handle core ...
FOUND_CORE:
# check next type...
op add i i 1
jump LOOP always 0 0
```

Block type names for `sensor @type`: `@core-nucleus`, `@memory-cell`, `@message`, `@switch`, `@micro-processor`, `@logic-processor`, `@hyper-processor`, `@logic-display`, etc.

### Color codes in print
mlog supports color tags for message blocks:
```
print "[accent]Title[]"          # accent color (orange)
print "[red]Warning[]"           # red
print "[green]OK[]"              # green
print "[yellow]Label[white] val" # yellow label, white value
print "\n"                       # newline
```

### Processor specs
| Type | Size | Links | Speed |
|------|------|-------|-------|
| micro-processor | 1x1 | 7 | 120 instr/tick |
| logic-processor | 2x2 | 10 | 480 instr/tick |
| hyper-processor | 3x3 | 25 | 480 instr/tick |

### Common `op` operations
Math: `add`, `sub`, `mul`, `div`, `idiv`, `mod`, `pow`, `abs`, `sqrt`, `floor`, `ceil`, `rand`
Compare: `equal`, `notEqual`, `lessThan`, `lessThanEq`, `greaterThan`, `greaterThanEq`
Logic: `land`, `and`, `or`, `xor`, `not`
Trig: `sin`, `cos`, `tan`, `atan`

### Common `sensor` properties
Position: `@x`, `@y`, `@rotation`
Health: `@health`, `@maxHealth`
Items: `@totalItems`, `@itemCapacity`, `@copper`, `@lead`, `@titanium`, `@silicon`, `@thorium`
State: `@enabled`, `@team`, `@dead`, `@type`, `@flag`, `@controlled`
Unit: `@speed`, `@range`, `@mineX`, `@mineY`, `@mining`, `@boosting`, `@shooting`

### Jump conditions
`equal`, `notEqual`, `lessThan`, `lessThanEq`, `greaterThan`, `greaterThanEq`, `strictEqual`, `always`

## Workflow Tips

### Writing code to a processor
1. Call `logic_blocks_list` to find processor coordinates
2. Call `processor_read` to see current links (important for getlink indices!)
3. Write code with `processor_write` — links are preserved
4. Call `message_read` on a linked message to verify output

### Debugging
- If message is empty, check: is printflush targeting the right link?
- Call `processor_read` to verify code was written correctly
- Write a simple `print "test" / printflush msg` to isolate issues
- Check jump addresses — off-by-one is the most common bug

### Schematic creation
Use `schematic_create` with blocks array. Each block needs `type`, `x`, `y`. Processors also need `code`. Factories can have `plan` (integer index).

Block positions use Mindustry's packed coordinate system. For adjacent 1x1 blocks, just increment x or y.

The returned base64 string can be imported in-game: Schematics menu → Import from clipboard.

## Unit IDs (Serpulo, v158)
```
0:dagger  5:nova   10:crawler 15:flare  20:mono  25:risso  30:retusa
1:mace    6:pulsar 11:atrax   16:horizon 21:poly  26:minke  31:oxynoe
2:fortress 7:quasar 12:spiroct 17:zenith  22:mega  27:bryde  32:cyerce
3:scepter 8:vela   13:arkyid  18:antumbra 23:quad  28:sei    33:aegires
4:reign   9:corvus 14:toxopid 19:eclipse  24:oct   29:omura  34:navanax
```
