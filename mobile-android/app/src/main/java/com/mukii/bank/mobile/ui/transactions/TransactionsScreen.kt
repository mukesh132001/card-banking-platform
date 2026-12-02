package com.mukii.bank.mobile.ui.transactions

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.mukii.bank.mobile.data.api.TransactionView
import com.mukii.bank.mobile.ui.Labels
import com.mukii.bank.mobile.ui.Money
import com.mukii.bank.mobile.ui.components.ErrorMessage
import com.mukii.bank.mobile.ui.theme.CreditGreen

/** Start loading the next page when the user is this many rows from the bottom. */
private const val LOAD_MORE_THRESHOLD = 5

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun TransactionsScreen(
    title: String,
    currency: String,
    state: TransactionsUiState,
    onLoadMore: () -> Unit,
    onBack: () -> Unit,
) {
    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text(title, maxLines = 1, overflow = TextOverflow.Ellipsis) },
                navigationIcon = { TextButton(onClick = onBack) { Text("Back") } },
            )
        },
    ) { padding ->
        val listState = rememberLazyListState()
        val nearEnd by remember {
            derivedStateOf {
                val lastVisible = listState.layoutInfo.visibleItemsInfo.lastOrNull()?.index ?: 0
                lastVisible >= listState.layoutInfo.totalItemsCount - LOAD_MORE_THRESHOLD
            }
        }
        val loadMore by rememberUpdatedState(onLoadMore)
        // Infinite scroll: ask for the next page as the end of the list comes into view.
        LaunchedEffect(nearEnd, state.items.size, state.loading, state.endReached) {
            if (nearEnd && !state.loading && !state.endReached && state.error == null) {
                loadMore()
            }
        }

        LazyColumn(
            state = listState,
            modifier = Modifier
                .fillMaxSize()
                .padding(padding),
        ) {
            items(state.items, key = { it.id }) { transaction ->
                TransactionRow(transaction, currency)
                HorizontalDivider()
            }
            item {
                ListFooter(state = state, onRetry = onLoadMore)
            }
        }
    }
}

@Composable
private fun TransactionRow(transaction: TransactionView, currency: String) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(Modifier.weight(1f)) {
            Text(
                transaction.merchant ?: transaction.description ?: "Transaction",
                style = MaterialTheme.typography.bodyLarge,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            val category = transaction.category?.let { " · $it" } ?: ""
            Text(
                Labels.date(transaction.postedAt) + category,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
        Spacer(Modifier.width(12.dp))
        val isCredit = transaction.direction == "CREDIT"
        Text(
            Money.formatSigned(transaction.signedAmount, currency),
            style = MaterialTheme.typography.bodyLarge,
            fontWeight = FontWeight.Medium,
            color = if (isCredit) CreditGreen else MaterialTheme.colorScheme.onSurface,
        )
    }
}

@Composable
private fun ListFooter(state: TransactionsUiState, onRetry: () -> Unit) {
    val modifier = Modifier
        .fillMaxWidth()
        .padding(16.dp)
    when {
        state.loading -> Box(modifier, contentAlignment = Alignment.Center) { CircularProgressIndicator() }
        state.error != null -> ErrorMessage(state.error, onRetry, modifier)
        state.endReached && state.items.isEmpty() -> Text("No transactions yet.", modifier)
        state.endReached -> Text(
            "That's everything.",
            modifier,
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
}
