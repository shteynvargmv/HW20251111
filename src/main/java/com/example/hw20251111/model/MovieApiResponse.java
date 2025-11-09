package com.example.hw20251111.model;

import com.fasterxml.jackson.annotation.JsonProperty;

import java.util.ArrayList;

//public class MovieApiResponse {
//    @JsonProperty("Search")
//    public ArrayList<Movie> search;
//    public String totalResults;
//    @JsonProperty("Response")
//    public String response;
//
//}


public class MovieApiResponse{
    @JsonProperty("Search")
    public ArrayList<Movie> search;
    public String totalResults;
    @JsonProperty("Response")
    public String response;

    public MovieApiResponse() {
        this.search = new ArrayList<>();
        this.totalResults = "0";
        this.response = "";
    }

    public ArrayList<Movie> getSearch() {
        return search;
    }

    public String getTotalResults() {
        return totalResults;
    }

    public String getResponse() {
        return response;
    }
}