package io.github.landwarderer.futon.sync.ui

import android.content.ContentProviderOperation
import android.content.ContentValues
import android.net.Uri
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import dagger.hilt.android.testing.HiltAndroidRule
import dagger.hilt.android.testing.HiltAndroidTest
import io.github.landwarderer.futon.R
import io.github.landwarderer.futon.sync.data.model.MangaSyncDto
import io.github.landwarderer.futon.sync.data.model.MangaTagSyncDto
import org.junit.Before
import org.junit.Rule
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith

@HiltAndroidTest
@RunWith(AndroidJUnit4::class)
class SyncProviderTest {

	@get:Rule
	val hiltRule = HiltAndroidRule(this)

	@Before
	fun setUp() {
		hiltRule.inject()
	}

	@Test
	fun insertsNegativeMangaAndTagIdsBeforeTheirRelation() {
		val context = InstrumentationRegistry.getInstrumentation().targetContext
		val authority = context.getString(R.string.sync_authority_history)
		val client = checkNotNull(context.contentResolver.acquireContentProviderClient(authority))

		val mangaId = -System.currentTimeMillis()
		val tagId = mangaId - 1
		val baseUri = Uri.parse("content://$authority")
		val mangaUri = baseUri.buildUpon().appendPath("manga").build()
		val tagsUri = baseUri.buildUpon().appendPath("tags").build()
		val mangaTagsUri = baseUri.buildUpon().appendPath("manga_tags").build()

		try {
			client.applyBatch(arrayListOf(
				ContentProviderOperation.newInsert(mangaUri)
					.withValues(MangaSyncDto(
						id = mangaId,
						title = "sync-provider-test",
						altTitle = null,
						url = "test://manga/$mangaId",
						publicUrl = "test://manga/$mangaId",
						rating = 0f,
						contentRating = null,
						coverUrl = "",
						largeCoverUrl = null,
						tags = emptySet(),
						state = null,
						author = null,
						source = "sync-provider-test",
					).toContentValues())
					.build(),
				ContentProviderOperation.newInsert(tagsUri)
					.withValues(MangaTagSyncDto(
						id = tagId,
						title = "sync-provider-test",
						key = "sync-provider-test",
						source = "sync-provider-test",
					).toContentValues())
					.build(),
				ContentProviderOperation.newInsert(mangaTagsUri)
					.withValues(ContentValues().apply {
						put("manga_id", mangaId)
						put("tag_id", tagId)
					})
					.build(),
			))

			checkNotNull(client.query(
				mangaUri,
				arrayOf("manga_id"),
				"manga_id = ?",
				arrayOf(mangaId.toString()),
				null,
			)).use { cursor ->
				assertTrue(cursor.moveToFirst())
			}
			checkNotNull(client.query(
				tagsUri,
				arrayOf("tag_id"),
				"tag_id = ?",
				arrayOf(tagId.toString()),
				null,
			)).use { cursor ->
				assertTrue(cursor.moveToFirst())
			}
		} finally {
			client.delete(mangaTagsUri, "manga_id = ? AND tag_id = ?", arrayOf(mangaId.toString(), tagId.toString()))
			client.delete(tagsUri, "tag_id = ?", arrayOf(tagId.toString()))
			client.delete(mangaUri, "manga_id = ?", arrayOf(mangaId.toString()))
			client.close()
		}
	}

}
