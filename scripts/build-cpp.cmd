@echo off
setlocal
if not defined BLOG_DEV_ROOT set "BLOG_DEV_ROOT=D:\09_SW\_Dev"
if not defined VCPKG_ROOT set "VCPKG_ROOT=%BLOG_DEV_ROOT%\vcpkg"
set "BLOG_VCPKG=%VCPKG_ROOT%"
set "VS=%BLOG_DEV_ROOT%\VisualStudio\Community"
call "%VS%\VC\Auxiliary\Build\vcvars64.bat" >nul || exit /b 1
set "VCPKG_ROOT=%BLOG_VCPKG%"
set "PATH=%VS%\Common7\IDE\CommonExtensions\Microsoft\CMake\CMake\bin;%PATH%"
cd /d "%~dp0..\blog-cpp" || exit /b 1
cmake --preset windows %* || exit /b 1
cmake --build --preset windows || exit /b 1
ctest --preset windows || exit /b 1
