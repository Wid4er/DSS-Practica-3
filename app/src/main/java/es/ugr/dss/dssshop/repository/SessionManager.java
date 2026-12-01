package es.ugr.dss.dssshop.repository;
import es.ugr.dss.dssshop.model.ApiModels.Identity;

public class SessionManager {
    private volatile String authorization;
    private Identity identity;
    public synchronized void open(Identity identity, String authorization) {
        this.identity = identity; this.authorization = authorization;
    }
    public synchronized void clear() { authorization = null; identity = null; }
    public String authorization() { return authorization; }
    public synchronized String username() { return identity == null ? null : identity.username; }
    public synchronized boolean isLoggedIn() { return identity != null; }
    public synchronized boolean isAdmin() { return identity != null && identity.isAdmin(); }
}
