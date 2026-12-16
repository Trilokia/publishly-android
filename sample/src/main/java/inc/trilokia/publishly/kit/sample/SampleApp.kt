package inc.trilokia.publishly.kit.sample

import android.app.Application
import inc.trilokia.publishly.kit.drops.Drops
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

    /**
     * Code drops, built here so a reminder can ask `enabled` with no screen open. There is no file: the
     * sample shows made-up drops (DropsScreen). A real app passes url = "https://your-site/drops.json"
     * and enabled = { !isPro }
     */
    val drops by lazy { Drops(this, source = { null }, enabled = { true }) }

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
