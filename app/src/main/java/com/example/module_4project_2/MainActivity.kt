package com.example.module_4project_2

import android.content.Intent
import android.os.Bundle
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import androidx.recyclerview.widget.LinearLayoutManager
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.database.DataSnapshot
import com.google.firebase.database.DatabaseError
import com.google.firebase.database.FirebaseDatabase
import com.google.firebase.database.ValueEventListener
import com.example.module_4project_2.databinding.ActivityMainBinding
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

class MainActivity : AppCompatActivity() {

    private lateinit var binding: ActivityMainBinding
    private lateinit var auth: FirebaseAuth
    private lateinit var chatAdapter: ChatAdapter

    private val messages = mutableListOf<Message>()
    private var currentUserName = "User"

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityMainBinding.inflate(layoutInflater)
        setContentView(binding.root)

        auth = FirebaseAuth.getInstance()

        setupRecyclerView()
        setupClickListeners()
        checkUserAuthentication()
    }

    private fun setupRecyclerView() {
        chatAdapter = ChatAdapter(messages, currentUserName)
        binding.recyclerViewMessages.apply {
            layoutManager = LinearLayoutManager(this@MainActivity).apply {
                stackFromEnd = true
            }
            adapter = chatAdapter
        }
    }

    private fun setupClickListeners() {
        binding.buttonSend.setOnClickListener {
            sendMessage()
        }

        binding.buttonLogout.setOnClickListener {
            auth.signOut()
            startActivity(Intent(this, LoginActivity::class.java))
            finish()
        }
    }

    private fun checkUserAuthentication() {
        val user = auth.currentUser
        if (user == null) {
            startActivity(Intent(this, LoginActivity::class.java))
            finish()
        } else {
            currentUserName = user.email?.substringBefore("@") ?: "User"
            binding.textViewCurrentName.text = currentUserName
            chatAdapter.updateCurrentUserName(currentUserName)
            listenForMessages()
        }
    }

    private fun listenForMessages() {
        val database = FirebaseDatabase.getInstance()
        val messagesRef = database.getReference("messages")

        messagesRef.addValueEventListener(object : ValueEventListener {
            override fun onDataChange(snapshot: DataSnapshot) {
                messages.clear()
                for (messageSnapshot in snapshot.children) {
                    val message = messageSnapshot.getValue(Message::class.java)
                    message?.let {
                        messages.add(it)
                    }
                }
                messages.sortBy { it.timestamp }
                chatAdapter.notifyDataSetChanged()
                binding.recyclerViewMessages.scrollToPosition(messages.size - 1)
            }

            override fun onCancelled(error: DatabaseError) {
                Toast.makeText(this@MainActivity, "Failed to load messages", Toast.LENGTH_SHORT).show()
            }
        })
    }

    private fun sendMessage() {
        val messageText = binding.editTextMessage.text?.toString()?.trim() ?: ""
        if (messageText.isEmpty()) return

        val database = FirebaseDatabase.getInstance()
        val messagesRef = database.getReference("messages")
        val messageId = messagesRef.push().key ?: return

        val timestamp = System.currentTimeMillis()
        val timeString = SimpleDateFormat("HH:mm", Locale.getDefault()).format(Date(timestamp))

        val message = Message(
            id = messageId,
            text = messageText,
            sender = currentUserName,
            timestamp = timestamp,
            timeString = timeString
        )

        messagesRef.child(messageId).setValue(message)
            .addOnSuccessListener {
                binding.editTextMessage.text?.clear()
            }
    }
}
