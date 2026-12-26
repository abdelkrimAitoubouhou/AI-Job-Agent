package com.jobagent.jobcollection.service;

import org.springframework.stereotype.Component;
import org.springframework.web.util.HtmlUtils;
import javax.xml.XMLConstants;
import javax.xml.parsers.DocumentBuilderFactory;
import com.jobagent.job.entity.enums.JobType;
import com.jobagent.job.entity.enums.WorkMode;
import org.w3c.dom.*;
import org.xml.sax.InputSource;
import java.io.StringReader;
import java.time.*;
import java.time.format.DateTimeFormatter;
import java.time.format.DateTimeParseException;
import java.time.LocalDate;
import java.util.*;
import java.util.regex.*;

@Component
public class RssFeedReader {
    private static final int MAX_FEED_BYTES = 5 * 1024 * 1024;
    private final JobSourceHttpClient httpClient;

    public RssFeedReader(JobSourceHttpClient httpClient) {
        this.httpClient = httpClient;
    }

    public List<RssJobItem> read(String url) {
        String xml = httpClient.getText(
            url, "application/rss+xml,application/atom+xml,application/xml,text/xml,*/*", MAX_FEED_BYTES
        );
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
                String creator = first(value(e,"company"), value(e,"employer"),
                    value(e,"author"), value(e,"creator"));
                String pub = first(value(e,"pubDate"), value(e,"published"), value(e,"updated"), value(e,"date"));
                String details = title + " " + Objects.toString(description, "");
                JobCompensationParser.Compensation compensation =
                    JobCompensationParser.parse(details);
                String expiration = first(value(e, "validThrough"), value(e, "expiresAt"),
                    value(e, "expirationDate"));
                LocalDateTime expiresAt = parseDate(expiration);
                if (title == null || title.isBlank() || link == null || link.isBlank()) continue;
                result.add(new RssJobItem(clean(title), clean(description), link.trim(),
                    clean(creator), parseDate(pub), extractSkills(details), detectJobType(details),
                    detectWorkMode(details), clean(value(e, "location")),
                    compensation == null ? null : compensation.min(),
                    compensation == null ? null : compensation.max(),
                    compensation == null ? null : compensation.currency(),
                    expiresAt == null ? null : expiresAt.toLocalDate()));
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
    }
    private String clean(String s) {
        if (s==null) return null;
        return HtmlUtils.htmlUnescape(s.replaceAll("<[^>]*>", " "))
            .replaceAll("\\s+"," ").trim();
    }
    private LocalDateTime parseDate(String raw) {
        if (raw==null || raw.isBlank()) return null;
        try {
            return ZonedDateTime.parse(raw, DateTimeFormatter.RFC_1123_DATE_TIME)
                .withZoneSameInstant(ZoneOffset.UTC).toLocalDateTime();
        }
        catch (DateTimeParseException ignored) {}
        try { return OffsetDateTime.parse(raw).withOffsetSameInstant(ZoneOffset.UTC).toLocalDateTime(); }
        catch (DateTimeParseException ignored) {}
        try { return LocalDateTime.parse(raw); }
        catch (DateTimeParseException ignored) {
            try { return LocalDate.parse(raw).atStartOfDay(); }
            catch (DateTimeParseException ignoredDate) { return null; }
        }
    }

    private JobType detectJobType(String text) {
        String value = text.toLowerCase(Locale.ROOT);
        if (value.contains("intern") || value.contains("stage")) return JobType.INTERNSHIP;
        if (value.contains("freelance")) return JobType.FREELANCE;
        if (value.contains("temporary") || value.contains("temp role")) return JobType.TEMPORARY;
        if (value.contains("cdd") || value.contains("fixed-term")) return JobType.CDD;
        if (value.contains("cdi") || value.contains("full-time") || value.contains("permanent")) return JobType.CDI;
        return JobType.UNKNOWN;
    }

    private WorkMode detectWorkMode(String text) {
        String value = text.toLowerCase(Locale.ROOT);
        if (value.contains("remote")) return WorkMode.REMOTE;
        if (value.contains("hybrid")) return WorkMode.HYBRID;
        if (value.contains("on-site") || value.contains("onsite")) return WorkMode.ON_SITE;
        return null;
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
