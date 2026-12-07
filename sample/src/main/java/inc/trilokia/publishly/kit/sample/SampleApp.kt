package inc.trilokia.publishly.kit.sample

import android.app.Application
import inc.trilokia.publishly.kit.feedback.Feedback
import inc.trilokia.publishly.kit.feedback.FeedbackSend

/**
 * Feedback is built here, at process start, so crashes are caught from the first screen on and the
 * View feedback screen finds it after Android restarted the process. The other features are built
 * where they're used (MainActivity).
 */
class SampleApp : Application() {
    lateinit var feedback: Feedback
        private set

    override fun onCreate() {
        super.onCreate()
        // Mail goes to feedback+sample@example.com: one inbox, one filter per app. A real app puts its own address here
        feedback = Feedback(
            this,
            send = FeedbackSend.Email("feedback@example.com", plusTag = true),
            appKey = "sample",
            extras = { mapOf("Prompt style" to "chosen on Home", "Demo build" to "yes") },
        )
        feedback.log("App started")
    }
}
