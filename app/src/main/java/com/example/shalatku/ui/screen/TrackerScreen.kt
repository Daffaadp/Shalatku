package com.example.shalatku.ui.screen

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.Button
import androidx.compose.material3.Checkbox
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.example.shalatku.Prayer

@Composable
fun TrackerScreen(
    prayers: List<Prayer>,
    donePrayers: Set<String>,
    doneCount: Int,
    onToggle: (String) -> Unit,
    onClear: () -> Unit,
    onPrayerClick: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier
            .fillMaxSize()
            .padding(16.dp)
    ) {
        Text(
            text = "$doneCount of ${prayers.size} prayers done today",
            style = MaterialTheme.typography.titleMedium
        )

        Button(
            onClick = onClear,
            modifier = Modifier.padding(vertical = 8.dp)
        ) {
            Text("Clear All")
        }

        LazyColumn(
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            items(prayers) { prayer ->
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable { onPrayerClick(prayer.name) }
                        .padding(vertical = 4.dp)
                ) {
                    Checkbox(
                        checked = prayer.name in donePrayers,
                        onCheckedChange = {
                            onToggle(prayer.name)
                        }
                    )

                    Text(
                        prayer.name,
                        modifier = Modifier.padding(start = 8.dp)
                    )
                }
            }
        }
    }
}
