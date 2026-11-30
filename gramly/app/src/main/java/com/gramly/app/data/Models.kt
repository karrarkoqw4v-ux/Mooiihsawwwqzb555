package com.gramly.app.data

data class User(
    val id: Long,
    val username: String,
    val email: String,
    val phone: String,
    val fullName: String,
    val bio: String,
    val website: String,
    val avatar: String?,
    val seed: Int,
    val isPrivate: Boolean,
    val createdAt: Long,
    val isDemo: Boolean,
)

data class Post(
    val id: Long,
    val userId: Long,
    val caption: String,
    val image: String?,
    val seed: Int,
    val location: String,
    val createdAt: Long,
    val isReel: Boolean,
)

data class PostView(
    val post: Post,
    val author: User,
    val likes: Int,
    val comments: Int,
    val liked: Boolean,
    val saved: Boolean,
)

data class Comment(val id: Long, val postId: Long, val user: User, val text: String, val createdAt: Long)

data class StoryItem(val id: Long, val user: User, val seed: Int, val image: String?, val createdAt: Long)

data class Message(val id: Long, val fromId: Long, val toId: Long, val text: String, val createdAt: Long)

data class Conversation(val other: User, val last: Message, val unread: Int)

data class Notif(val id: Long, val actor: User, val type: String, val postId: Long?, val text: String, val createdAt: Long)

data class ProfileStats(val posts: Int, val followers: Int, val following: Int, val likes: Int, val iFollow: Boolean)
