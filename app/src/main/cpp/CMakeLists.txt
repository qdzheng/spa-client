cmake_minimum_required(VERSION 3.22.1)
project("fwknop-client")

add_library(fwknop SHARED
    fwknop_client.c
    libfko/fko_funcs.c
    libfko/fko_message.c
    libfko/fko_rand_value.c
    libfko/fko_digest.c
    libfko/fko_encryption.c
    libfko/fko_hmac.c
    libfko/fko_util.c
    libfko/fko_user.c
    libfko/fko_decode.c
    libfko/fko_encode.c
    libfko/fko_error.c
    libfko/fko_timestamp.c
    libfko/fko_client_timeout.c
    libfko/fko_nat_access.c
    libfko/fko_server_auth.c
    libfko/strlcat.c
    libfko/strlcpy.c
    libfko/base64.c
    libfko/rijndael.c
    libfko/md5.c
    libfko/sha1.c
    libfko/sha2.c
    libfko/sha3.c
    libfko/hmac.c
    libfko/cipher_funcs.c
    libfko/digest.c
)

target_include_directories(fwknop PRIVATE
    .
    ./libfko
)

find_library(log-lib log)
target_link_libraries(fwknop PRIVATE ${log-lib})
target_compile_definitions(fwknop PRIVATE HAVE_CONFIG_H)
