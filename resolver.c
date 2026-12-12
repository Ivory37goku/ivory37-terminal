// Use Android's system resolver, including Private DNS, before entering Ubuntu.
#include <arpa/inet.h>
#include <netdb.h>
#include <stdio.h>
static int resolve(const char *name) {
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
    fflush(stdout);
    return count==0;
}
int main(void) {
    int result = resolve("ports.ubuntu.com");
    result |= resolve("pypi.org");
    result |= resolve("files.pythonhosted.org");
    return result;
}
