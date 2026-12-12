// Use Android's system resolver, including Private DNS, before entering Ubuntu.
#include <arpa/inet.h>
#include <netdb.h>
#include <stdio.h>
int main(void) {
    const char *name = "ports.ubuntu.com";
    struct addrinfo hints = { .ai_family=AF_UNSPEC, .ai_socktype=SOCK_STREAM };
    struct addrinfo *all = NULL;
    if (getaddrinfo(name,NULL,&hints,&all)) return 1;
    int count=0;
    for (struct addrinfo *a=all; a; a=a->ai_next) {
        char ip[INET6_ADDRSTRLEN];
        if (a->ai_family!=AF_INET && a->ai_family!=AF_INET6) continue;
        if (!getnameinfo(a->ai_addr,a->ai_addrlen,ip,sizeof(ip),NULL,0,NI_NUMERICHOST)) {
            printf("%s %s\n",ip,name);
            ++count;
        }
    }
    freeaddrinfo(all);
    return count==0;
}
