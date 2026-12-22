// pinalive ayrıcalıklı UserService — Shizuku uid 2000 process'inde çalışır.
package com.pinalive.core.shizuku;

interface IUserService {
    /** Shizuku tarafından process sonlandırılırken çağrılır (destroy transaction). */
    void destroy() = 16777114;

    /** Bir shell komutunu uid 2000'de çalıştır, birleşik stdout+stderr çıktısını döndür. */
    String exec(String command) = 1;
}
