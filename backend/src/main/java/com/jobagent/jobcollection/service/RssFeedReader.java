package com.jobagent.jobcollection.service;

import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientException;
import javax.xml.XMLConstants;
import javax.xml.parsers.DocumentBuilderFactory;
import org.w3c.dom.*;
import org.xml.sax.InputSource;
import java.io.StringReader;
import java.time.*;
import java.time.format.DateTimeFormatter;
import java.time.format.DateTimeParseException;
import java.util.*;
import java.util.regex.*;

@Component
public class RssFeedReader {
    private final RestClient restClient = RestClient.builder()
        .defaultHeader("User-Agent", "AI-Job-Agent/1.0")
        .build();

    public List<RssJobItem> read(String url) {
        String xml = restClient.get().uri(url).retrieve().body(String.class);
        if (xml == null || xml.isBlank()) return List.of();
        try {
            DocumentBuilderFactory factory = DocumentBuilderFactory.newInstance();
            factory.setFeature("http://apache.org/xml/features/disallow-doctype-decl", true);
            factory.setFeature("http://xml.org/sax/features/external-general-entities", false);
            factory.setFeature("http://xml.org/sax/features/external-parameter-entities", false);
            factory.setAttribute(XMLConstants.ACCESS_EXTERNAL_DTD, "");
            factory.setAttribute(XMLConstants.ACCESS_EXTERNAL_SCHEMA, "");
            Document doc = factory.newDocumentBuilder().parse(new InputSource(new StringReader(xml)));
            NodeList items = doc.getElementsByTagName("item");
            if (items.getLength() == 0) items = doc.getElementsByTagNameNS("*", "entry");
            List<RssJobItem> result = new ArrayList<>();
            for (int i=0; i<items.getLength(); i++) {
                Element e = (Element) items.item(i);
                String title = value(e, "title");
                String description = first(value(e,"description"), value(e,"summary"), value(e,"content"));
                String link = value(e,"link");
                if (link == null || link.isBlank()) {
                    NodeList links = e.getElementsByTagName("link");
                    if (links.getLength()>0 && links.item(0) instanceof Element le) {
                        link = le.getAttribute("href");
                    }
                }
                String creator = first(value(e,"author"), value(e,"creator"));
                String pub = first(value(e,"pubDate"), value(e,"published"), value(e,"updated"), value(e,"date"));
                if (title == null || title.isBlank() || link == null || link.isBlank()) continue;
                result.add(new RssJobItem(clean(title), clean(description), link.trim(),
                    clean(creator), parseDate(pub), extractSkills((title+" "+Objects.toString(description,""))), null));
            }
            return result;
        } catch (Exception ex) {
            throw new IllegalStateException("Unable to parse RSS/Atom feed: " + ex.getMessage(), ex);
        }
    }
    private String value(Element parent, String tag) {
        NodeList nodes = parent.getElementsByTagName(tag);
        if (nodes.getLength()==0) nodes = parent.getElementsByTagNameNS("*", tag);
        return nodes.getLength()==0 ? null : nodes.item(0).getTextContent();
    }
    private String first(String... values) {
        for (String value : values) {
            if (value != null && !value.isBlank()) {
                return value;
            }
        }
        return null;
    }    private String clean(String s) {
        if (s==null) return null;
        return s.replaceAll("<[^>]*>", " ").replaceAll("&nbsp;"," ")
            .replaceAll("&amp;","&").replaceAll("\\s+"," ").trim();
    }
    private LocalDateTime parseDate(String raw) {
        if (raw==null || raw.isBlank()) return null;
        try { return ZonedDateTime.parse(raw, DateTimeFormatter.RFC_1123_DATE_TIME).toLocalDateTime(); }
        catch (DateTimeParseException ignored) {}
        try { return OffsetDateTime.parse(raw).toLocalDateTime(); }
        catch (DateTimeParseException ignored) {}
        try { return LocalDateTime.parse(raw); }
        catch (DateTimeParseException ignored) { return null; }
    }
    private List<String> extractSkills(String text) {
        if (text==null) return List.of();
        List<String> dictionary = List.of("java","spring boot","spring security","spring data jpa",
            "hibernate","postgresql","mysql","docker","kubernetes","react","angular","typescript",
            "javascript","python","git","rabbitmq","redis","junit","mockito","aws","azure",
            "microservices","rest api","maven","jenkins","linux");
        String lower=text.toLowerCase(Locale.ROOT);
        return dictionary.stream().filter(s -> Pattern.compile("(?<![a-z0-9])"+Pattern.quote(s)+"(?![a-z0-9])").matcher(lower).find()).toList();
    }
}
