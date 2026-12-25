package com.example

import android.app.Application
import android.content.Context
import androidx.test.core.app.ApplicationProvider
import com.example.viewmodel.WorkspaceViewModel
import org.junit.Assert.*
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class ExampleRobolectricTest {

  @Test
  fun `read string from context`() {
    val context = ApplicationProvider.getApplicationContext<Context>()
    val appName = context.getString(R.string.app_name)
    assertTrue("Expected non-blank app_name", appName.isNotBlank())
    val composerHint = context.getString(R.string.composer_hint)
    assertFalse("Composer should not prompt AI commands", composerHint.contains("/ai", ignoreCase = true))
  }

  @Test
  fun `photo click to chat and whatsapp inside features update workspace state`() {
    val app = ApplicationProvider.getApplicationContext<Application>()
    val vm = WorkspaceViewModel(app)

    vm.openOrStartDirectChatWithPerson(
      name = "Meera Patel",
      subtitle = "Surat Teacher",
      phoneRaw = "9825011223",
      photoUrl = ""
    )
    val stateAfterOpen = vm.uiState.value
    val openedId = stateAfterOpen.selectedChatId
    assertNotNull(openedId)
    assertEquals(openedId, stateAfterOpen.mobileOpenChatId)
    assertTrue(stateAfterOpen.threads.any { it.id == openedId && it.title == "Meera Patel" })

    vm.sendQuickLocationToChat(openedId!!, "Ring Road Campus")
    assertTrue(vm.uiState.value.messages.any { it.chatId == openedId && it.text.contains("Location Pin") })

    vm.sendContactCardToChat(openedId, "Patel Stationery", "+91 98765 43210", "Supplier")
    assertTrue(vm.uiState.value.messages.any { it.chatId == openedId && it.text.contains("Contact Card") })

    val targetIds = vm.uiState.value.threads.take(2).map { it.id }
    vm.broadcastMessageToThreads(targetIds, "Tomorrow morning schedule updated")
    targetIds.forEach { tid ->
      assertTrue(vm.uiState.value.messages.any { it.chatId == tid && it.text.contains("Broadcast") })
    }

    val parsed = com.example.ai.DharmAiRepository.parseSuperWorkAssistJson(
      """
      {
        "workCategory": "Business & GST",
        "summary": "Total ₹11,800 including ₹1,800 GST.",
        "readyToSendDraft": "Invoice ready for Patel Traders: ₹11,800 total.",
        "spokenReply": "Your invoice total with 18 percent GST is eleven thousand eight hundred rupees.",
        "suggestedActionLabel": "Create Task",
        "actionType": "CREATE_TASK",
        "actionPayload": "Send GST bill to Patel Traders",
        "nextSteps": ["Share UPI link", "Confirm dispatch"]
      }
      """.trimIndent()
    )
    assertNotNull(parsed)
    assertEquals("Business & GST", parsed?.workCategory)
    assertEquals(2, parsed?.nextSteps?.size)
    assertEquals("Create Task", parsed?.suggestedActionLabel)
    assertEquals("CREATE_TASK", parsed?.actionType)
    assertEquals("Send GST bill to Patel Traders", parsed?.actionPayload)
  }

  @Test
  fun `cloud call signaling overlay transitions and remote termination work cleanly`() {
    val app = ApplicationProvider.getApplicationContext<Application>()
    val vm = WorkspaceViewModel(app)

    var endedId = ""
    vm.presentOutgoingCloudCall(
      callId = "call_out_1",
      peerName = "Priya Web",
      convId = "dm_me_priya",
      isVideo = true,
      callbacks = WorkspaceViewModel.CloudCallCallbacks(
        onEnd = { endedId = it }
      )
    )
    assertEquals("call_out_1", vm.uiState.value.activeCall?.callId)
    assertTrue(vm.uiState.value.activeCall?.isRinging == true)

    vm.markCloudCallConnected("call_out_1")
    assertFalse(vm.uiState.value.activeCall?.isRinging == true)

    vm.endCall()
    assertNull(vm.uiState.value.activeCall)
    assertEquals("call_out_1", endedId)

    var acceptedId = ""
    vm.presentIncomingCloudCall(
      callId = "call_in_2",
      peerName = "Rohan Android",
      peerHandle = "@rohan",
      convId = "dm_me_rohan",
      isVideo = false,
      callbacks = WorkspaceViewModel.CloudCallCallbacks(
        onAccept = { acceptedId = it }
      )
    )
    assertTrue(vm.uiState.value.activeCall?.isIncomingWaiting == true)
    vm.acceptIncomingCall()
    assertEquals("call_in_2", acceptedId)
    assertFalse(vm.uiState.value.activeCall?.isIncomingWaiting == true)

    vm.terminateCloudCallRemotely("call_in_2", "ended")
    assertNull(vm.uiState.value.activeCall)
  }
}
