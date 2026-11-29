# Prepare a Spell — drawing capture

The player holds Left Shift and uses the primary mouse button to trace one or more strokes on
the arena. Each mouse release lifts the pen. Releasing Left Shift submits the whole gesture
once and fixes the aim where the drawing was made. Gameplay continues while ink stays in
surface coordinates.

## Controls and outcomes

| Step | Event | Capture and visible outcome |
| --- | --- | --- |
| 1 | Fresh Left Shift press | Arm an empty capture. Discard any prior fade or message. |
| 2 | Fresh primary press, drag and release | Start a stroke, append samples and end the stroke. A release at a different coordinate adds its final sample. |
| 2a | Primary press again while armed | Start a separate stroke. Repeated Shift presses, right Shift, other buttons and a drag without a captured press have no effect. |
| 2b | Pointer leaves the surface | Interrupt while a stroke is open. Moving outside between strokes keeps the armed drawing intact. |
| 2c | Escape, focus loss, deactivation, resize, display-scale change or surface removal | Clear live ink and drop the capture. The next observed Left Shift release rearms input. Focus return starts no capture. |
| 3 | Release Left Shift with an open stroke | Close it at the last captured point and submit all strokes. Later drag and mouse-up events without a new stroke have no effect. |
| 3a | Release Left Shift with no points | End capture quietly. A single in-bounds tap is a real one-point stroke. |
| 3b | Nonfinite coordinates or a point beyond the 50,000-point limit | Clear the whole gesture and report the failure. Raw paths are never truncated. |
| 4 | Queue accepts the snapshot | Show “Drawing submitted” for about one second. Live ink becomes a frozen 300 ms fade. |
| 4a | Queue is full or closed | Clear ink and show retry feedback. Requests are neither overwritten nor retried automatically. |
| 4b | Raster or consumer fails | Show delivery failure for the most recent visible submission only. A newer capture cannot be cleared by an older failure. |

Drawing mode is the default. The existing developer Fireball shortcut can be enabled for a
separate launch using the VM option `-Dspellbook.developmentCasting=true`. Only one mode
receives the primary mouse button. This checkout contains no Crystal shortcut. Coordinate any
future development shortcut with the same application mode before registering it.

## Values and responsibilities

| Noun or verb | Owner |
| --- | --- |
| Capture, append, close, cancel, admit | `DrawingCaptureInteractor`, one state machine behind the void input boundary |
| Point, stroke, gesture bounds, viewport, aim and identity | Immutable nested values in `DrawingSubmission` |
| Present a preview or result | `DrawingPresenter` formats feedback and updates `DrawingViewModel` |
| Translate Swing keyboard, button and pointer events | `DrawingInput` forwards semantic events through `DrawingController` |
| Paint wand ink and feedback | `DrawingLayer` reads the display state. It uses the subdued violet halo, cool inner line, 20 drifting sparks, and a small lit wand tip. |
| Admit and transfer completed gestures | `InMemoryDrawingDataAccessObject` implements the narrow, use-case-owned admission contract |
| Render clean source pixels | `DrawingImageHandoffAdapter` supplies a coordinate-only view to `CleanDrawingRasterizer` |
| Pair pixels with original paths | Immutable `CapturedDrawing` and its injected consumer contract |
| Assemble listeners, viewport source, timer and worker | `DrawingFeature` in `app` |

Coordinates are logical pixels, relative to the top-left of the drawing surface, with x
increasing right and y increasing down. Samples are ordered by stroke and input event,
with Swing input time in milliseconds. Drawing keeps all delivered press and drag samples and
the release sample when it changes position. Display scale is metadata in device pixels per
logical pixel. It does not multiply pointer coordinates or the clean image size.

The interactor maintains the extrema of the original points across strokes. At Shift release
it takes their bounding-box centre and applies the injected current viewport conversion
independently on each axis: world = origin + logical coordinate × world units per logical
pixel. The current fixed arena gives an identity conversion. Retain this world point even if a
future camera or the player moves. The submission ID is ordered within its process-local session
ID. Match both fields when correlating results across sessions.

## Image contracts and downstream boundary

**`clean-capture/1`** is a full-surface, 8-bit grayscale source image, normally 960 × 640,
at the recorded logical surface size. It uses black 0, white 255, round caps and joins,
a 3-logical-pixel pen, a 4× binary raster and a 4 × 4 average rounded to the nearest integer.
The image uses original paths only, including separations and any enclosed holes. Glow, cursor,
UI and scenery never enter this raster. This feature retains it with the original immutable
vectors and aim. The recognition worker consumes the completed payload in FIFO order.

**`vector-64-v1`** is the separate recognition contract. Generate it directly from the retained
vectors using one all-stroke box. The model uses a 50-pixel geometric span on the longer axis
and uniform scaling about centre (31.5, 31.5), a 2-pixel round pen, 4× supersampling and
Lanczos downsampling to 64 × 64. Inference receives `image` as float32 NCHW `[N,1,64,64]`
with grayscale samples divided by 255.0. Avoid resizing the source image into this input.
Preserve pen-up gaps, rotation, aspect ratio and the original gesture. Recognition owns
degenerate and tiny-gesture rejection, Java parity against the exported model's vector,
tensor, logit and decision fixtures, and selection of the identified spell. A recognition
rejection yields no cast.

The pre-fit input policy requires at least 6 logical pixels in the longer dimension and
6 pixels of traced length across strokes, excluding pen-up travel. This gameplay guard
is independent of the frozen CNN thresholds.

The single drawing worker lazily loads one local CPU session using the bundled model and
compact recognition-config.json containing the exported labels and frozen thresholds. It verifies resource SHA-256 digests and releases per-inference
native resources after each prediction. The worker closes its session on exit.
`RecognitionInteractor` compares an accepted ID with the casting registry.
`RecognitionPresenter` delivers the decision on Swing's thread. A registered ID queues one
cast for the game loop, an unavailable ID produces named feedback, and rejection prompts a
redraw. Model failure shows a retry message. Closing a session discards pending results;
starting a newer gesture suppresses obsolete drawing feedback while still allowing earlier
accepted casts from the same active session.

The Java CPU dependency is ONNX Runtime 1.20.0; the export reference used Python 1.20.1.
Public-fixture tests compare 18 exact raster hashes, all loop measurements (absolute tolerance
1e-7), logits (relative 1e-4 plus absolute 1e-5), labels and decisions. These are compatibility
tests. The exported model's known Whirlwind rejection rate remains a gameplay limitation.
Model attribution accompanies the resources under `recognition/ATTRIBUTION.txt`.

## Threads and walkthrough

Input, capture policy, presentation and paint run on Swing's event thread. Capture appends
individual input samples and previews coalesce on a 16 ms timer when ink has changed. Closed
strokes are immutable and reused. The existing game loop continues independently.

On release the interactor freezes the paths and aim, tries a short admission operation and
notifies the presenter. A single worker takes admitted entries in FIFO order, constructs
clean pixels, and calls the consumer off the UI and game-loop threads. Capacity is four
waiting entries plus the in-flight drawing. The consumer receives no mutable capture or UI
object. Upon cancellation there is no queue entry; upon queue refusal there is no worker task.
Window close stops admission and drops waiting work. Downstream work already started may
finish and should discard results belonging to a closed session. Delivery exceptions are
reported via the event thread and correlated to the currently visible submission.

See [the class and sequence diagrams](../diagrams/drawing-capture.puml). Source-raster
fixtures under `src/test/resources/drawing` cover a ring, separated intersecting strokes with a
dot, and a pen-up gap. The tests also check black holes and gaps, white centreline and
antialiased edges. These fixtures verify the source contract; the recognition model has its own
fixtures and parity checks.
