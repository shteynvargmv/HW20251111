package com.example.hw20251111.model;

import com.fasterxml.jackson.annotation.JsonProperty;

//public class Movie {
//    @JsonProperty("Title")
//    public String title;
//    @JsonProperty("Year")
//    public String year;
//    public String imdbID;
//    @JsonProperty("Type")
//    public String type;
//    @JsonProperty("Poster")
//    public String poster;
//}




public class Movie{
    @JsonProperty("Title")
    public String title;
    @JsonProperty("Year")
    public String year;
    public String imdbID;
    @JsonProperty("Type")
    public String type;
    @JsonProperty("Poster")
    public String poster;
}
