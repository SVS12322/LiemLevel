package vn.liem.liemlevel.data;

import java.util.UUID;
import java.util.concurrent.CompletableFuture;

/**
 * Truu tuong hoa luu tru (SQLite / MySQL). Tat ca thao tac IO deu bat dong bo,
 * tra ve CompletableFuture de tang tren khong block main thread.
 */
public interface Database {

    /** Tao bang + chuan bi connection pool. Goi 1 lan luc enable. */
    void init() throws Exception;

    /** Dong pool / giai phong. Goi luc disable. */
    void close();

    /** Tai du lieu 1 player (tao ban ghi moi neu chua co). */
    CompletableFuture<PlayerData> load(UUID uuid, String name);

    /** Luu (upsert) toan bo du lieu player. */
    CompletableFuture<Void> save(PlayerData data);

    /** Xoa ban ghi (dung khi can xoa hoan toan). */
    CompletableFuture<Void> delete(UUID uuid);
}
