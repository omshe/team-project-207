# Prepare a Spell — drawing capture

The player presses and drags the left mouse button inside the arena to draw a spell.
Releasing the button submits one deliberate stroke and fixes the world aim using the last
painted viewport. Gameplay continues while the ink stays in surface coordinates.

## Controls and outcomes

| Step | Event | Capture and visible outcome |
| --- | --- | --- |
| 1 | Primary press inside the arena | Start a fresh stroke at the pointer and clear prior feedback. |
| 2 | Drag while the primary button is held | Append samples to the current stroke. Shift does not start, finish or modify it. |
| 2a | Other button, repeated press, or drag without a fresh press | Ignore the event. |
| 2b | Pointer leaves the surface | Discard the drag. Moving back inside or releasing cannot submit it. |
| 2c | Escape, focus loss, deactivation, resize, scale change or surface removal | Cancel the drag. A fresh press can start again even if mouse-up happened in another window. Escape while drawing cancels only. A fresh idle Escape pauses. |
| 3 | Primary release inside the arena | Include the final location if it changed and submit the completed stroke once. |
| 3a | Click or drag spanning less than six logical pixels | Clear the ink quietly without allocating a submission ID, queuing a drawing or showing redraw feedback. |
| 3b | Nonfinite coordinates or a point beyond the 50,000-point limit | Clear the whole gesture and report the failure. Raw paths are never truncated. |
| 4 | Queue accepts the snapshot | Show no message. Live ink becomes a frozen 300 ms fade. |
| 4a | Queue is full or closed | Clear ink and show retry feedback. Requests are neither overwritten nor retried automatically. |
| 4b | Raster or consumer fails | Show delivery failure for the most recent visible submission only. A newer capture cannot be cleared by an older failure. |

Drawing mode is the default. To test spells directly, launch with the VM option
`-Dspellbound.developmentCasting=true`. In development casting mode, left-click
requests Fireball and a fresh E press requests Crystal Burst toward the cursor.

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

The interactor maintains the extrema of the original points in the stroke. At mouse release
it takes their bounding-box centre and applies the injected current viewport conversion
independently on each axis: world = origin + logical coordinate × world units per logical
pixel. The viewport origin comes from the last painted frame. The world aim stays fixed if
the camera or player moves during recognition. The submission ID is ordered within its process-local session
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

Capture applies the existing six-logical-pixel minimum span before queue admission. For a
single continuous stroke, traced length is at least its longer axis span. Recognition retains
the same pre-fit span and pen-down length checks for original vector inputs. The CNN thresholds
and image formats are independent of this control change.

The single drawing worker lazily loads one local CPU session using the bundled model and
compact recognition-config.json containing the exported labels and frozen thresholds. It verifies resource SHA-256 digests and releases per-inference
native resources after each prediction. The worker closes its session on exit.
`RecognitionInteractor` compares an accepted ID with the casting registry.
`RecognitionPresenter` delivers the decision on Swing's thread. A registered ID queues one
cast for the game loop and shows no message. Every other outcome fizzles the fading ink
where it was drawn, with "FIZZLE!", a reason and the fizzle sound: an unavailable ID names the
spell ("Frost Lock is not learned yet"), rejection says "Unknown rune", and model failure
says "Recognition failed. Try again". Closing a session discards pending results;
starting a newer gesture suppresses obsolete drawing feedback while still allowing earlier
accepted casts from the same active session.

The Java CPU dependency is ONNX Runtime 1.20.0; the export reference used Python 1.20.1.
Public-fixture tests compare 18 exact raster hashes, all loop measurements (absolute tolerance
1e-7), logits (relative 1e-4 plus absolute 1e-5), labels and decisions. These are compatibility
tests. The exported model's known Whirlwind rejection rate remains a gameplay limitation.
Model attribution accompanies the resources under `recognition/ATTRIBUTION.txt`.

## Threads and walkthrough

Input, capture policy, presentation and paint run on Swing's event thread. Capture appends
individual samples. Press publishes pen-down immediately, and subsequent previews coalesce
on a 16 ms timer. A finished stroke is immutable. The existing game loop continues independently.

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
