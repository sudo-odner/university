FROM mcr.microsoft.com/dotnet/sdk:10.0 AS build
ARG LAB=1
WORKDIR /src
COPY Lab${LAB}/Lab${LAB}.csproj .
RUN dotnet restore
COPY Lab${LAB}/ .
RUN dotnet publish --no-restore -c Release -o /out

FROM mcr.microsoft.com/dotnet/runtime:10.0
COPY --from=build /out/ /app/
ARG LAB=1
ENV LAB_DLL=/app/Lab${LAB}.dll
WORKDIR /data
ENTRYPOINT ["sh", "-c", "exec dotnet \"$LAB_DLL\" \"$@\"", "--"]
