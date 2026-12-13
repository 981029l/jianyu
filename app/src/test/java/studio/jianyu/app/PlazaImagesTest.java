package studio.jianyu.app;

import org.json.JSONArray;
import org.json.JSONObject;
import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.annotation.Config;

import static org.junit.Assert.*;

@RunWith(RobolectricTestRunner.class)
@Config(manifest = Config.NONE, sdk = 27)
public class PlazaImagesTest {
    private static final String HOST = "https://img.pipiwangcom.com";

    private static InspirationRepository.PageResult page(JSONObject item) throws Exception {
        item.put("id", 42).put("prompt", "水面");
        return InspirationRepository.parsePlazaPage(new JSONObject()
                .put("items", new JSONArray().put(item)).put("hasMore", false), 1);
    }

    @Test public void resolvesRelativeThumbnailsAndFullImages() throws Exception {
        InspirationRepository.PageResult result = page(new JSONObject()
                .put("thumbs", new JSONArray().put("/media/gen/s.png"))
                .put("images", new JSONArray().put("media/gen/l.png")));
        assertFalse(result.hasMore);
        assertEquals(1, result.items.size());
        InspirationRepository.Item item = result.items.get(0);
        assertEquals(HOST + "/media/gen/s.png", item.thumbUrl);
        assertEquals(HOST + "/media/gen/l.png", item.imageUrl);
    }

    @Test public void preservesAbsoluteHttpsWithQueryAndSkipsBadEntries() throws Exception {
        String url = "https://cdn.example.org/images/a%20b.png?w=512&h=512";
        InspirationRepository.Item item = page(new JSONObject()
                .put("thumbs", new JSONArray().put(JSONObject.NULL).put("bad url").put(url))
                .put("cover", "/unused.png")).items.get(0);
        assertEquals(url, item.thumbUrl);
        assertEquals(url, item.imageUrl);
    }

    @Test public void fallsBackToCoverAndImageUrl() throws Exception {
        InspirationRepository.Item item = page(new JSONObject()
                .put("thumbs", new JSONArray()).put("cover", "/media/gen/cover.png")
                .put("imageUrl", "/media/gen/full.png")).items.get(0);
        assertEquals(HOST + "/media/gen/cover.png", item.thumbUrl);
        assertEquals(HOST + "/media/gen/full.png", item.imageUrl);
        item = page(new JSONObject().put("imageUrl", "/media/gen/only.png")).items.get(0);
        assertEquals(HOST + "/media/gen/only.png", item.thumbUrl);
    }

    @Test public void ignoresUnusableAddresses() throws Exception {
        for (String url : new String[]{"http://example.org/a", "file:///image.png",
                "https://user@example.org/a", "https://", "/", "null", "bad path"}) {
            assertTrue(url, page(new JSONObject().put("cover", url)).items.isEmpty());
        }
    }

    @Test public void restoresLegacyPlazaFavoriteWithoutChangingItsKey() throws Exception {
        InspirationRepository.Item favorite = InspirationRepository.Item.fromJson(new JSONObject()
                .put("source", "plaza").put("id", "42").put("thumbUrl", "/media/gen/old.png"));
        assertEquals("plaza:42", favorite.uniqueKey());
        assertEquals(HOST + "/media/gen/old.png", favorite.thumbUrl);
        assertEquals(favorite.thumbUrl, favorite.imageUrl);
    }
}
