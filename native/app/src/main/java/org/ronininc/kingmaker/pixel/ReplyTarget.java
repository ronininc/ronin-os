package org.ronininc.kingmaker.pixel;

import java.util.Objects;

record ReplyTarget(String notificationKey,long postTime,long notificationEpoch,String profile,
                   String conversation,Object actionToken,String resultKey) {
    boolean sameForConfirmation(ReplyTarget current,int candidateCount) {
        return candidateCount==1 && current!=null && actionToken!=null && resultKey!=null
                && Objects.equals(this,current);
    }
}
