FROM golang:1.25-alpine AS build
WORKDIR /src
ENV GOTOOLCHAIN=auto
RUN apk add --no-cache git ca-certificates
COPY go.mod go.sum* ./
RUN go mod download
COPY . .
RUN CGO_ENABLED=0 GOOS=linux go build -o /out/watchily-api ./cmd/api \
 && CGO_ENABLED=0 GOOS=linux go build -o /out/watchily-worker ./cmd/worker

FROM alpine:3.21
RUN apk add --no-cache ca-certificates wget
WORKDIR /app
COPY --from=build /out/watchily-api /app/watchily-api
COPY --from=build /out/watchily-worker /app/watchily-worker
COPY migrations /app/migrations
ENV ADDR=:8080
EXPOSE 8080
USER nobody
CMD ["/app/watchily-api"]
