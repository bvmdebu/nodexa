package com.bvmdebu.nodexa.core.store

import com.bvmdebu.nodexa.core.model.ChatMessage
import com.bvmdebu.nodexa.core.model.Contact
import com.bvmdebu.nodexa.core.model.FriendRequest
import com.bvmdebu.nodexa.core.model.HubPost
import com.bvmdebu.nodexa.core.model.MessageState
import com.bvmdebu.nodexa.core.model.Story

/** Persistence contracts; SQLDelight implementations land in v0.3. */
interface ContactRepository {
    suspend fun all(): List<Contact>
    suspend fun byId(id: String): Contact?
    suspend fun upsert(contact: Contact)
    suspend fun remove(id: String)
}

interface MessageRepository {
    suspend fun forContact(contactId: String): List<ChatMessage>
    suspend fun append(message: ChatMessage)
    suspend fun updateState(messageId: String, state: MessageState)
}

interface FriendRequestRepository {
    suspend fun all(): List<FriendRequest>
    suspend fun add(request: FriendRequest)
    suspend fun remove(requestId: String)
}

interface SocialRepository {
    suspend fun posts(): List<HubPost>
    suspend fun addPost(post: HubPost)
    suspend fun stories(): List<Story>
    suspend fun addStory(story: Story)
}
