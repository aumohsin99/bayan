package io.github.aumohsin99.bayan.recording

/**
 * Called by [RecorderService] once a recording is safely saved (or cancelled).
 * The app wiring decides what happens next, e.g. enqueue [ProcessRecordingWorker].
 */
interface RecordingEvents {
    fun onSaved(id: String)
    fun onCancelled(id: String)
}
