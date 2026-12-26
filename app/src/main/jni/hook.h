#ifndef HOOK_H
#define HOOK_H

int installHook(void* targetAddr, int retval);
int removeHook(void* targetAddr);
int findAndHookX509Verify(const char* moduleName);

#endif
