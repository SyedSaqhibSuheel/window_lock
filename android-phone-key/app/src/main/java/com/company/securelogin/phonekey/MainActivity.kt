package com.company.securelogin.phonekey

import android.content.Context
import android.os.Bundle
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import androidx.lifecycle.lifecycleScope
import androidx.recyclerview.widget.LinearLayoutManager
import com.company.securelogin.phonekey.databinding.ActivityMainBinding
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

class MainActivity : AppCompatActivity() {
    private lateinit var binding: ActivityMainBinding
    private lateinit var adapter: ChallengeAdapter
    private val backendClient = BackendClient()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityMainBinding.inflate(layoutInflater)
        setContentView(binding.root)

        adapter = ChallengeAdapter(
            onApprove = { decide(it, true) },
            onDeny = { decide(it, false) }
        )

        binding.challengesRecyclerView.layoutManager = LinearLayoutManager(this)
        binding.challengesRecyclerView.adapter = adapter

        val prefs = getSharedPreferences("phone-key", Context.MODE_PRIVATE)
        binding.baseUrlEditText.setText(prefs.getString(KEY_BASE_URL, "http://10.0.2.2:8080"))
        binding.phoneDeviceIdEditText.setText(prefs.getString(KEY_PHONE_ID, ""))

        binding.saveButton.setOnClickListener {
            prefs.edit()
                .putString(KEY_BASE_URL, binding.baseUrlEditText.text?.toString()?.trim())
                .putString(KEY_PHONE_ID, binding.phoneDeviceIdEditText.text?.toString()?.trim())
                .apply()
            showStatus("Saved settings")
        }

        binding.refreshButton.setOnClickListener {
            refreshChallenges()
        }

        refreshChallenges()
    }

    private fun refreshChallenges() {
        val baseUrl = binding.baseUrlEditText.text?.toString()?.trim().orEmpty().trimEnd('/')
        val phoneDeviceId = binding.phoneDeviceIdEditText.text?.toString()?.trim().orEmpty()
        if (baseUrl.isBlank() || phoneDeviceId.isBlank()) {
            showStatus("Enter backend URL and phone device id first.")
            adapter.submitList(emptyList())
            return
        }

        binding.refreshButton.isEnabled = false
        showStatus("Loading challenges...")
        lifecycleScope.launch {
            runCatching {
                withContext(Dispatchers.IO) {
                    backendClient.fetchPendingChallenges(baseUrl, phoneDeviceId)
                }
            }.onSuccess { challenges ->
                binding.refreshButton.isEnabled = true
                adapter.submitList(challenges)
                showStatus("Loaded ${challenges.size} challenge(s) for $phoneDeviceId")
            }.onFailure { error ->
                binding.refreshButton.isEnabled = true
                adapter.submitList(emptyList())
                showStatus(error.message ?: "Failed to load challenges")
            }
        }
    }

    private fun decide(item: ChallengeItem, approved: Boolean) {
        val baseUrl = binding.baseUrlEditText.text?.toString()?.trim().orEmpty().trimEnd('/')
        lifecycleScope.launch {
            runCatching {
                withContext(Dispatchers.IO) {
                    backendClient.decide(baseUrl, item.id, item.phoneDeviceId, approved)
                }
            }.onSuccess {
                Toast.makeText(
                    this@MainActivity,
                    if (approved) "Approved ${item.id}" else "Denied ${item.id}",
                    Toast.LENGTH_SHORT
                ).show()
                refreshChallenges()
            }.onFailure { error ->
                Toast.makeText(this@MainActivity, error.message ?: "Request failed", Toast.LENGTH_LONG).show()
            }
        }
    }

    private fun showStatus(message: String) {
        binding.statusTextView.text = message
    }

    companion object {
        private const val KEY_BASE_URL = "base_url"
        private const val KEY_PHONE_ID = "phone_device_id"
    }
}
