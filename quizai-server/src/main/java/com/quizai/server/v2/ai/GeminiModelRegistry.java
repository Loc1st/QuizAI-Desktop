package com.quizai.server.v2.ai;

import com.quizai.server.web.ApiException;
import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;
import java.time.*;
import java.util.*;
import java.util.concurrent.*;
import java.util.concurrent.locks.ReentrantLock;
import tools.jackson.databind.JsonNode;

/** In-memory catalog and per-format capability evidence. No endpoint or cost inferred from a name. */
final class GeminiModelRegistry {
    interface Discovery { JsonNode list(String query,AiBudget budget); }
    private final Set<String> allowed;
    private final String preferred;
    private final Clock clock;
    private final ReentrantLock refresh=new ReentrantLock();
    private volatile List<String> catalog=List.of();
    private volatile Instant expires=Instant.MIN,nextRefresh=Instant.MIN;
    private final Map<String,Instant> failed=new ConcurrentHashMap<>();
    private final Map<String,String> verified=new ConcurrentHashMap<>();
    GeminiModelRegistry(String allowlist,String preferred,Clock clock){
        this.clock=clock;this.preferred=preferred;
        var values=new LinkedHashSet<String>();
        for(String value:allowlist.split(",")){value=value.strip().replaceFirst("^models/","");if(!value.isEmpty()){if(!safe(value))throw new IllegalArgumentException("Invalid Gemini allowed model name");values.add(value);}}
        if(values.size()>8)throw new IllegalArgumentException("At most eight approved Gemini models");
        // An explicit local override is also explicit operator model authorization.
        if(preferred!=null&&!preferred.isBlank()){if(!safe(preferred))throw new IllegalArgumentException("Invalid Gemini model override");values.add(preferred);}
        if(values.size()>8)throw new IllegalArgumentException("At most eight approved Gemini models including override");
        allowed=Set.copyOf(values);
    }
    boolean configured(){return !allowed.isEmpty();}
    // Google documents automatic rerouting of this retired ID at replacement pricing.
    static boolean safe(String name){return !name.equals("gemini-2.5-flash")&&name.matches("gemini-[A-Za-z0-9.]+-flash(?:-lite)?(?:-[0-9]+)?");}
    List<String> candidates(Discovery source,AiBudget budget,boolean force){
        Instant now=clock.instant();
        if((force||!now.isBefore(expires))&&!now.isBefore(nextRefresh)){
            if(!refresh.tryLock()){
                if(catalog.isEmpty())throw new ApiException(503,"AI đang kiểm tra danh sách model; thử lại sau.");
            }else try{
                now=clock.instant();
                if((force||!now.isBefore(expires))&&!now.isBefore(nextRefresh)){
                    nextRefresh=now.plusSeconds(60);
                    var names=new LinkedHashSet<String>();String token="";var tokens=new HashSet<String>();
                    for(int page=0;page<3;page++){
                        JsonNode root=source.list("?pageSize=100"+(token.isEmpty()?"":"&pageToken="+URLEncoder.encode(token,StandardCharsets.UTF_8)),budget);
                        if(!root.path("models").isArray())throw new ApiException(502,"Danh sách model AI không hợp lệ.");
                        for(var m:root.path("models")){
                            String name=m.path("name").asText("").replaceFirst("^models/","");boolean generates=false;
                            for(var method:m.path("supportedGenerationMethods"))if("generateContent".equals(method.asText()))generates=true;
                            if(generates&&allowed.contains(name)&&safe(name))names.add(name);
                        }
                        token=root.path("nextPageToken").asText("");
                        if(token.isEmpty())break;
                        if(token.length()>2048||!tokens.add(token)||page==2)throw new ApiException(502,"Danh sách model AI vượt giới hạn phân trang an toàn.");
                    }
                    var sorted=new ArrayList<>(names);sorted.sort(Comparator.comparingInt((String n)->n.equals(preferred)?0:n.contains("flash-lite")?1:2).thenComparing(Comparator.reverseOrder()));
                    catalog=List.copyOf(sorted);expires=now.plusSeconds(3600);
                }
            }finally{refresh.unlock();}
        }
        return catalog.stream().filter(n->!clock.instant().isBefore(failed.getOrDefault(n,Instant.MIN))).toList();
    }
    String format(String model,boolean json){return verified.get(model+(json?":json":":text"));}
    void verified(String model,boolean json,String format){verified.put(model+(json?":json":":text"),format);failed.remove(model);}
    void fail(String model){failed.put(model,clock.instant().plusSeconds(60));verified.remove(model+":json");verified.remove(model+":text");}
    int verifiedCount(){return (int)catalog.stream().filter(n->format(n,false)!=null||format(n,true)!=null).count();}
}
