#!/usr/bin/env bash
# Create a disposable SSH target with its own kernel and Docker daemon.
set -euo pipefail
umask 077
cd "$RUNNER_TEMP"
mkdir -p "$HOME/.ssh"
ssh-keygen -q -t ed25519 -N '' -f deploy_key
ssh-keygen -q -t ed25519 -N '' -f host_key
printf '[127.0.0.1]:2222 %s\n' "$(cat host_key.pub)" >> "$HOME/.ssh/known_hosts"
echo 'instance-id: sharecheck' > meta-data
cat > user-data <<EOF
#cloud-config
users:
  - name: $DEPLOY_USER
    shell: /bin/bash
    sudo: ALL=(ALL) NOPASSWD:ALL
    ssh_authorized_keys:
      - $(cat deploy_key.pub)
ssh_pwauth: false
ssh_keys:
  ed25519_private: |
$(sed 's/^/    /' host_key)
  ed25519_public: $(cat host_key.pub)
package_update: true
packages:
  - docker.io
  - python3-requests
runcmd:
  - [systemctl, enable, --now, docker]
EOF
cloud-localds seed.img user-data meta-data
base=https://cloud.debian.org/images/cloud/bookworm/latest
disk=debian-12-genericcloud-amd64.qcow2
curl -fsSL --retry 4 "$base/$disk" -o "$disk"
curl -fsSL --retry 4 "$base/SHA512SUMS" | grep -F "$disk" | grep -E "qcow2$" | sha512sum -c -
qemu-img resize "$disk" 10G
sudo qemu-system-x86_64 -enable-kvm -cpu host -m 2048 -smp 2 \
  -drive file="$disk",if=virtio,format=qcow2 \
  -drive file=seed.img,if=virtio,format=raw,readonly=on \
  -netdev user,id=lan,hostfwd=tcp:127.0.0.1:2222-:22 \
  -device virtio-net-pci,netdev=lan -display none -serial file:console.log \
  -pidfile machine.pid -daemonize
target=(ssh -o BatchMode=yes -o ConnectTimeout=4 -o StrictHostKeyChecking=yes -p 2222 -i deploy_key "$DEPLOY_USER@127.0.0.1")
for attempt in {1..60}; do
  if "${target[@]}" true 2>/dev/null; then break; fi
  sleep 3
done
"${target[@]}" 'set -e; sudo cloud-init status --wait || test $? = 2; sudo docker version --format "{{.Server.Version}}"; uname -sr; systemd-detect-virt'
test "$("${target[@]}" cat /proc/sys/kernel/random/boot_id)" != "$(cat /proc/sys/kernel/random/boot_id)"
echo 'Target kernel boot ID differs from controller.'
