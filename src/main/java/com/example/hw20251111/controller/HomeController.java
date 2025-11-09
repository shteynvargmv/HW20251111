package com.example.hw20251111.controller;

import com.example.hw20251111.model.*;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.client.RestTemplate;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/home")
public class HomeController {

    Map<String, MovieApiResponse> cacheData = new HashMap<>();
    Cache cache = new Cache(60 * 1000 * 5);


    @GetMapping("/search")
    public ResponseEntity<?> search(
            @RequestParam String title,
            @RequestParam(required = false, defaultValue = "1") Integer page,
            @RequestParam(required = false, defaultValue = "10") Integer size // Dz
    ) {

        List<String> ValidationErrors = new ArrayList<>();
        if (title.isEmpty()) {
            ValidationErrors.add("Input Error: title is empty");
        }
        if (page <= 0) {
            ValidationErrors.add("Input Error: page " + page + " <= 0");
        }
        if (size <= 0) {
            ValidationErrors.add("Input Error: page " + size + " <= 0");
        }
        if (!ValidationErrors.isEmpty()) {
            return ResponseEntity.status(HttpStatus.BAD_REQUEST)
                    .body(ErrorResponse.badRequest("Input Errors", ValidationErrors));
        }

        Map<String, String> params = new HashMap<>();
        params.put("title", title);
        params.put("page", Integer.toString(page));
        params.put("size", Integer.toString(size));
        CacheKey cacheKey = new CacheKey("/search", params);
        MovieApiResponse cached = (MovieApiResponse) cache.get(cacheKey);

        if (cached != null) {
            System.out.println("Запрос из кэша, title: " + title +
                    ", page: " + page +
                    ", size: " + size);
            return ResponseEntity.ok(cached);
        }

        params = new HashMap<>();
        params.put("title", title);
        CacheKey cacheKeyAll = new CacheKey("/search", params);
        MovieApiResponse cachedAll = (MovieApiResponse) cache.get(cacheKeyAll);

        MovieApiResponse resultAll = new MovieApiResponse();
        int pages = 0;
        if (cachedAll != null) {
            resultAll = cachedAll;
            System.out.println("Запрос из кэша, title: " + title);
            pages = (int) Math.ceil((double) Integer.parseInt(resultAll.totalResults) / size);
        } else if (size != 10) {
            resultAll.search = getAll(title);
            int totalResults = resultAll.search.size();
            resultAll.totalResults = String.valueOf(totalResults);
            if (size > 0) {
                pages = (int) Math.ceil((double) totalResults / size);
            }
            cache.put(cacheKeyAll, resultAll);
            System.out.println("Сохранено в кэш, title: " + title);
        } else {
            ResponseEntity<?> response10 = get10(title, page);
            if (response10.getStatusCode().is2xxSuccessful()) {
                cache.put(cacheKey, response10.getBody());
                System.out.println("Сохранено в кэш, title: " + title +
                        ", page: " + page +
                        ", size: " + 10);
            }
            return response10;
        }

        MovieApiResponse result = new MovieApiResponse();

        if (page > pages) {
            return ResponseEntity.status(HttpStatus.NOT_FOUND)
                    .body(ErrorResponse.notFound("Page " + page + " not found"));
        }

        result.totalResults = resultAll.totalResults;
        for (int i = (page - 1) * size; i < page * size && i < resultAll.search.size(); i++) {
            result.search.add(resultAll.search.get(i));
        }

        cache.put(cacheKey, result);
        System.out.println("Сохранено в кэш, title: " + title +
                ", page: " + page +
                ", size: " + size);

        return ResponseEntity.ok(result);
    }

    private ResponseEntity<?> get10(String title, Integer page) {
        System.out.println("Запрос из API, title: " + title +
                ", page: " + page +
                ", size: " + 10);
        RestTemplate restTemplate = new RestTemplate();
        ResponseEntity<MovieApiResponse> response;

        String url = "https://www.omdbapi.com/?s=" + title.toLowerCase() +
                "&apiKey=266b43cd&page=" + page;
        System.out.println("Send request # 1");
        response = restTemplate.getForEntity(url, MovieApiResponse.class);

        return ResponseEntity.status(response.getStatusCode()).body(response.getBody());
    }

    private ArrayList<Movie> getAll(String title) {

        System.out.println("Запрос из API, title: " + title);
        RestTemplate restTemplate = new RestTemplate();
        ArrayList<Movie> result = new ArrayList<>();
        ResponseEntity<MovieApiResponse> response;

        String url = "https://www.omdbapi.com/?s=" + title.toLowerCase() + "&apiKey=266b43cd";
        System.out.println("Send request # 1");
        response = restTemplate.getForEntity(url, MovieApiResponse.class);

        if (response.getStatusCode().is2xxSuccessful()) {
            MovieApiResponse body = response.getBody();
            if (body != null) {
                result = body.search;
                int totalResult = Integer.parseInt(body.totalResults);
                System.out.println(body.totalResults);
                int pages = (int) Math.ceil(totalResult / 10.0);

                for (int i = 2; i <= pages; i++) {
                    url = "https://www.omdbapi.com/?s=" + title.toUpperCase() + "&apiKey=266b43cd&page=" + i;
                    response = restTemplate.getForEntity(url, MovieApiResponse.class);
                    System.out.println("Send request " + i);
                    if (response.getStatusCode().is2xxSuccessful()) {
                        body = response.getBody();
                        if (body != null) {
                            result.addAll(body.search);
                        }
                    }
                }
            }
        }
        return result;
    }

    //  ** GET /api/home/cache/stats **
    //  - Статистика кеша
    //  - Пример: localhost:8080/api/home/cache/stats
    @GetMapping("/cache/stats")
    public ResponseEntity<?> cacheStats() {
        CacheStat cacheStat = new CacheStat(cache);
        if (!cacheStat.getCacheEntries().isEmpty()) {
            return ResponseEntity.ok(cacheStat);
        } else {
            return ResponseEntity.status(HttpStatus.NOT_FOUND)
                    .body(new HashMap<String, String>() {{
                        put("result", "Кэш пуст");
                    }});
        }
    }

    //  ** POST /api/home/cache/clear **
    //  - Очистить кеш
    //  - Пример: localhost:8080/api/home/cache/clear
    @PostMapping("/cache/clear")
    public ResponseEntity<HashMap<String, String>> cacheClear() {
        cache.clear();
        HashMap<String, String> result = new HashMap<>();
        if (cache.isEmpty()) {
            result.put("result", "Кэш успешно очищен");
        } else {
            result.put("result", "Очистить кэш не удалось");
        }
        return ResponseEntity.ok(result);
    }

    //  ** PUT /api/home/cache/ttl?minutes=5 **
    //  - Изменить время жизни
    //  - Пример: localhost:8080/api/home/cache/ttl?minutes=5
    @PutMapping("/cache/ttl")
    public ResponseEntity<?> ttl(
            @RequestParam Long minutes
    ) {
        List<String> ValidationErrors = new ArrayList<>();
        if (minutes <= 0) {
            ValidationErrors.add("Input Error: minutes <= 0");
        }
        if (!ValidationErrors.isEmpty()) {
            return ResponseEntity.status(HttpStatus.BAD_REQUEST)
                    .body(ErrorResponse.badRequest("Input Errors", ValidationErrors));
        }
        long milliseconds = minutes * 60 * 1000;
        cache.setTimeToLive(milliseconds);
        HashMap<String, String> result = new HashMap<>();
        if (cache.getTimeToLive() == milliseconds) {
            result.put("result", "Установлено время жизни кэша: " +
                    minutes + " минут");
        } else {
            result.put("result", "Время жизни кэша: " +
                    minutes + " минут установить не удалось");
        }
        return ResponseEntity.ok(result);
    }
}
